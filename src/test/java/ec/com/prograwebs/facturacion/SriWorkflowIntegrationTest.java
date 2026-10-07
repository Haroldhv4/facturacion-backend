package ec.com.prograwebs.facturacion;
import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import static ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import static ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import static ec.com.prograwebs.facturacion.sri.api.SriContracts.*;
import ec.com.prograwebs.facturacion.sri.application.SriService;
import ec.com.prograwebs.facturacion.sri.domain.*;
import ec.com.prograwebs.facturacion.payment.application.PaymentService;
import ec.com.prograwebs.facturacion.payment.api.PaymentContracts.MethodRequest;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.junit.jupiter.api.*;
import java.util.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.concurrent.*;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
@TestPropertySource(properties={"app.sri.encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=","app.sri.retry-delay-seconds=0"})
class SriWorkflowIntegrationTest extends CommercialTestSupport {
 @Autowired SriService sri;@Autowired PaymentService payments;
 @MockitoBean SriGateway gateway;@MockitoBean XmlSigner signer;
 UUID sale,method;
 @BeforeEach void sriFixture(){
  var p=catalog.get(company,product);var tax=catalog.createTax(company,new TaxRequest("ZERO","IVA zero","2","0",BigDecimal.ZERO,LocalDate.of(2000,1,1),null));
  catalog.saveProduct(company,product,new ProductRequest(p.sku(),p.name(),p.kind(),p.categoryId(),p.unitId(),p.price(),List.of(tax.id()),true,p.version()));
  inventory.adjust(company,warehouse,new Adjustment(UUID.randomUUID(),product,BigDecimal.TEN,BigDecimal.ONE,"Opening"));
  sale=documents.create(company,request(Kind.SALE,"1")).id();documents.confirm(company,sale,new Action(UUID.randomUUID()));
  method=payments.createMethod(company,new MethodRequest("TEST","Test","01",true)).id();
  sri.configure(company,branch,new Config(1,"001","Quito","Quito",false,"1792146739001"));
  when(signer.sign(anyString(),any(byte[].class),any(char[].class))).thenAnswer(a->a.getArgument(0));
  sri.certificate(company,new byte[]{1,2,3},"synthetic".toCharArray());
 }
 Issue issue(){return new Issue(UUID.randomUUID(),sale,1,method);}
 String authorization(String key){return "<RespuestaAutorizacionComprobante><autorizaciones><autorizacion><estado>AUTORIZADO</estado><numeroAutorizacion>"+key+"</numeroAutorizacion></autorizacion></autorizaciones></RespuestaAutorizacionComprobante>";}
 @Test void receptionAuthorizationAndReplayPreserveArtifacts(){
  var r=issue();var invoice=sri.issue(company,r);assertEquals(invoice.id(),sri.issue(company,r).id());
  when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("RECIBIDA","<estado>RECIBIDA</estado>"));
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  assertEquals("RECEIVED",sri.process(company,invoice.id()).status());assertEquals("AUTHORIZED",sri.process(company,invoice.id()).status());sri.process(company,invoice.id());
  verify(gateway,times(1)).receive(eq(1),anyString());verify(gateway,times(1)).authorize(1,invoice.accessKey());
  assertTrue(sri.artifact(company,invoice.id(),Artifact.AUTHORIZATION).contains(invoice.accessKey()));
  assertThrows(ConflictException.class,()->sri.issue(company,issue()));
 }
 @Test void ambiguousTimeoutQueriesAuthorizationBeforeResending(){
  var invoice=sri.issue(company,issue());when(gateway.receive(eq(1),anyString())).thenThrow(new IllegalStateException("Timeout"));
  assertEquals("RETRY_PENDING",sri.process(company,invoice.id()).status());
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  assertEquals("AUTHORIZED",sri.process(company,invoice.id()).status());verify(gateway,times(1)).receive(eq(1),anyString());
 }
 @Test void concurrentIssueCannotDuplicateSale()throws Exception{
  var start=new CountDownLatch(1);try(var pool=Executors.newFixedThreadPool(2)){
   Callable<Boolean> call=()->{authenticate();start.await();try{sri.issue(company,issue());return true;}catch(ConflictException e){return false;}};
   var a=pool.submit(call);var b=pool.submit(call);start.countDown();assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
  }
  assertEquals(1,sri.list(company,branch,0,20).size());
 }
 @Test void tenantIsolationCoversConfigurationArtifactsAndProcessing(){
  var invoice=sri.issue(company,issue());assertThrows(NotFoundException.class,()->sri.get(foreign,invoice.id()));
  assertThrows(NotFoundException.class,()->sri.artifact(foreign,invoice.id(),Artifact.GENERATED));
  assertThrows(NotFoundException.class,()->sri.process(foreign,invoice.id()));
  assertThrows(NotFoundException.class,()->sri.configure(foreign,branch,new Config(1,"001","Quito","Quito",false,"1792146739001")));
  verifyNoInteractions(gateway);
 }
 @Test void scheduledRetryUsesDurableQueue(){
  var invoice=sri.issue(company,issue());when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("RECIBIDA","<estado>RECIBIDA</estado>"));sri.process(company,invoice.id());
  db.update("UPDATE app.electronic_invoices SET next_attempt=CURRENT_TIMESTAMP+interval '1 day' WHERE company_id<>?",company);
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  org.springframework.security.core.context.SecurityContextHolder.clearContext();assertTrue(sri.processDue());authenticate();assertEquals("AUTHORIZED",sri.get(company,invoice.id()).status());
 }
 @Test void wrongAuthorizationKeyNeverAuthorizesInvoice(){
  var invoice=sri.issue(company,issue());when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("RECIBIDA","<estado>RECIBIDA</estado>"));sri.process(company,invoice.id());
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization("0".repeat(49))));assertEquals("RETRY_PENDING",sri.process(company,invoice.id()).status());
 }
 @Test void permanentReceptionErrorRejectsWhileRegisteredKeyWaits(){
  var invoice=sri.issue(company,issue());when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("DEVUELTA","<r><identificador>35</identificador></r>"));assertEquals("REJECTED",sri.process(company,invoice.id()).status());
 }
}
