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
 @Autowired ec.com.prograwebs.facturacion.sri.infrastructure.SriRepository sriRepository;
 @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
 @MockitoBean SriGateway gateway;@MockitoBean XmlSigner signer;
 UUID sale,method;
 @BeforeEach void sriFixture(){
  var p=catalog.get(company,product);var tax=catalog.createTax(company,new TaxRequest("ZERO","IVA zero","2","0",BigDecimal.ZERO,LocalDate.of(2000,1,1),null));
  catalog.saveProduct(company,product,new ProductRequest(p.sku(),p.name(),p.kind(),p.categoryId(),p.unitId(),p.price(),List.of(tax.id()),true,p.version()));
  inventory.adjust(company,warehouse,new Adjustment(UUID.randomUUID(),product,BigDecimal.TEN,BigDecimal.ONE,"Opening"));
  sale=documents.create(company,request(Kind.SALE,"1")).id();documents.confirm(company,sale,new Action(UUID.randomUUID()));
  method=payments.createMethod(company,new MethodRequest("TEST","Test","01",true)).id();
  sri.configure(company,branch,new Config(1,"001","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.of(2000,1,1),null));
  when(signer.sign(anyString(),any(byte[].class),any(char[].class))).thenAnswer(a->a.getArgument(0));
  sri.certificate(company,new byte[]{1,2,3},"synthetic".toCharArray());
  when(gateway.authorize(anyInt(),anyString())).thenReturn(new SriGateway.Reply("PENDING","<RespuestaAutorizacionComprobante><numeroComprobantes>0</numeroComprobantes></RespuestaAutorizacionComprobante>"));
 }
 Issue issue(){return new Issue(UUID.randomUUID(),sale,1,method);}
 @Test void storedSigningCertificateIsReusedAcrossTwoInvoices(){
  byte[] before=db.queryForObject("SELECT encrypted_bundle FROM app.sri_certificates WHERE company_id=?",byte[].class,company);
  var first=sri.issue(company,issue());
  assertEquals("SIGNED",sri.sign(company,first.id()).status());
  var secondSale=documents.create(company,request(Kind.SALE,"1")).id();
  documents.confirm(company,secondSale,new Action(UUID.randomUUID()));
  var second=sri.issue(company,new Issue(UUID.randomUUID(),secondSale,1,method));
  assertEquals("SIGNED",sri.sign(company,second.id()).status());
  assertNotEquals(first.id(),second.id());
  assertArrayEquals(before,db.queryForObject("SELECT encrypted_bundle FROM app.sri_certificates WHERE company_id=?",byte[].class,company));
  assertTrue(sri.certificateStatus(company).configured());
  verify(signer,times(3)).sign(anyString(),any(byte[].class),any(char[].class)); // 1 enrolment, 2 invoice signatures
 }
 @Test void certificateStatusIsPrivateAndDoesNotExposeSigningMaterial()throws Exception{
  var uri="/api/v1/companies/"+company+"/sri/certificate/status";
  // MockMvc can clear the thread-local SecurityContext. Verify subsequent
  // protected operations via authenticated HTTP instead of calling the service directly.
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(uri).header("Authorization",bearer))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control","no-store"))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.configured").value(true))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.password").doesNotExist())
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.encryptedBundle").doesNotExist());
  db.update("DELETE FROM app.sri_certificates WHERE company_id=?",company);
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(uri).header("Authorization",bearer))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.configured").value(false));
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);
  grants.assignRole(actor,company,grants.role("SRI_OPERATOR").orElseThrow());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(uri).header("Authorization",bearer))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
 }
 @Test void certificateUploadAcceptsMultipartTextPassword()throws Exception{
  String route="/api/v1/companies/"+company+"/sri/certificate";
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(route)
       .file(new org.springframework.mock.web.MockMultipartFile(
           "file","fixture.p12","application/x-pkcs12",new byte[]{5,6,7}))
       .param("password","synthetic-only")
       .with(request->{request.setMethod("PUT");return request;})
       .header("Authorization",bearer))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route+"/status")
       .header("Authorization",bearer))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.configured").value(true));
 }
 @Test void certificateValidationErrorReturnsOnlyWhitelistedStage()throws Exception{
  String route="/api/v1/companies/"+company+"/sri/certificate";
  when(signer.sign(anyString(),any(byte[].class),any(char[].class))).thenThrow(
      new ec.com.prograwebs.facturacion.sri.domain.CertificateValidationException(
        ec.com.prograwebs.facturacion.sri.domain.CertificateValidationException.Phase.PKCS12_OPEN));
  String response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart(route)
       .file(new org.springframework.mock.web.MockMultipartFile(
           "file","fixture.p12","application/x-pkcs12",new byte[]{5,6,7}))
       .param("password","synthetic-only")
       .with(request->{request.setMethod("PUT");return request;})
       .header("Authorization",bearer))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest())
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
       .string("X-Sri-Certificate-Stage","PKCS12_OPEN"))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
       .string("Cache-Control","no-store")).andReturn().getResponse().getContentAsString();
  assertFalse(response.contains("synthetic-only"));
  assertFalse(response.contains("fixture.p12"));
  assertFalse(response.contains("java.security"));
 }
 @Test void invoiceOperatorCannotReplaceCompanyCertificateOrFiscalConfiguration()throws Exception{
  var invoice=sri.issue(company,issue());byte[] bundle=db.queryForObject("SELECT encrypted_bundle FROM app.sri_certificates WHERE company_id=?",byte[].class,company);
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);grants.assignRole(actor,company,grants.role("SRI_OPERATOR").orElseThrow());grants.assignBranch(actor,company,branch);
  assertFalse(grants.hasPermission(actor,company,"sri:configure"));assertEquals("SIGNED",sri.sign(company,invoice.id()).status());
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->sri.configure(company,branch,new Config(1,"002","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.now(),null)));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->sri.certificate(company,new byte[]{4},"synthetic".toCharArray()));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/v1/companies/"+company+"/sri/certificate").file(new org.springframework.mock.web.MockMultipartFile("file","synthetic.p12","application/octet-stream",new byte[]{4})).file(new org.springframework.mock.web.MockMultipartFile("password","","text/plain","synthetic".getBytes(java.nio.charset.StandardCharsets.UTF_8))).with(request->{request.setMethod("PUT");return request;}).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isForbidden());
  assertArrayEquals(bundle,db.queryForObject("SELECT encrypted_bundle FROM app.sri_certificates WHERE company_id=?",byte[].class,company));
  authenticate();assertEquals("001",sri.configuration(company,branch,1).emissionPoint());
 }
 @Test void administrationInAnotherCompanyDoesNotGrantCertificateAuthority(){
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);grants.assignRole(actor,company,grants.role("SRI_OPERATOR").orElseThrow());
  memberships.saveAndFlush(new ec.com.prograwebs.facturacion.security.domain.UserCompanyAssignment(actor,foreign));grants.assignAdministrator(actor,foreign);
  assertTrue(grants.hasPermission(actor,foreign,"sri:configure"));assertFalse(grants.hasPermission(actor,company,"sri:configure"));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->sri.certificate(company,new byte[]{4},"synthetic".toCharArray()));
 }
 @Test void issuerReadLocksConfigurationAgainstConcurrentChanges()throws Exception{
  var locked=new CountDownLatch(1);var release=new CountDownLatch(1);
  try(var pool=Executors.newSingleThreadExecutor()){
   var reader=pool.submit(()->new org.springframework.transaction.support.TransactionTemplate(transactions).execute(status->{
    sriRepository.issuer(company,branch,1,LocalDate.now());locked.countDown();
    try{if(!release.await(15,TimeUnit.SECONDS))throw new IllegalStateException("Test release timeout");}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException(e);}return true;
   }));
   try{assertTrue(locked.await(10,TimeUnit.SECONDS));
    assertThrows(org.springframework.dao.DataAccessException.class,()->new org.springframework.transaction.support.TransactionTemplate(transactions).execute(status->{
     db.execute("SET LOCAL lock_timeout='200ms'");sri.configure(company,branch,new Config(1,"002","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.now(),null));return null;
    }));
   }finally{release.countDown();}
   assertTrue(reader.get(10,TimeUnit.SECONDS));assertEquals("001",sri.configuration(company,branch,1).emissionPoint());
  }
 }
 @Test void explicitFiscalProfileIsRequiredWithoutConsumingNumberOrIntent(){
  var intent=issue();db.update("UPDATE app.sri_config SET fiscal_profile=NULL,fiscal_valid_from=NULL,fiscal_valid_to=NULL WHERE company_id=?",company);
  assertNull(sri.configuration(company,branch,1).fiscalProfile());
  assertThrows(ConflictException.class,()->sri.issue(company,intent));
  assertEquals(0,db.queryForObject("SELECT count(*) FROM app.sri_sequences WHERE company_id=?",Integer.class,company));
  sri.configure(company,branch,new Config(1,"001","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.now(),LocalDate.now()));
  assertEquals(1,sri.issue(company,intent).sequence());
 }
 @Test void fiscalValidityAndReplayPreserveHistoricalInvoice(){
  var intent=issue();var invoice=sri.issue(company,intent);String original=sri.artifact(company,invoice.id(),Artifact.GENERATED);
  sri.configure(company,branch,new Config(1,"001","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.now().plusDays(1),null));
  assertEquals(invoice.id(),sri.issue(company,intent).id());assertEquals(original,sri.artifact(company,invoice.id(),Artifact.GENERATED));
  var another=documents.create(company,request(Kind.SALE,"1"));documents.confirm(company,another.id(),new Action(UUID.randomUUID()));
  assertThrows(ConflictException.class,()->sri.issue(company,new Issue(UUID.randomUUID(),another.id(),1,method)));
  sri.configure(company,branch,new Config(1,"001","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.now().minusDays(2),LocalDate.now().minusDays(1)));
  assertThrows(ConflictException.class,()->sri.issue(company,new Issue(UUID.randomUUID(),another.id(),1,method)));
  assertThrows(IllegalArgumentException.class,()->sri.configure(company,branch,new Config(1,"001","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.now(),LocalDate.now().minusDays(1))));
 }
 @Test void fiscalConfigurationHttpRequiresExplicitProfileAndTenantAccess()throws Exception{
  String route="/api/v1/companies/"+company+"/sri/branches/"+branch+"/configuration";
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(route).header("Authorization",bearer).contentType("application/json").content("{\"environment\":1,\"emissionPoint\":\"001\",\"matrixAddress\":\"Quito\",\"branchAddress\":\"Quito\",\"providerRuc\":\"1799999999001\"}"))
   .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isBadRequest());
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.fiscalProfile").value("GENERAL_NON_SPECIAL_NON_WITHHOLDING"));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route.replace(company.toString(),foreign.toString())).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
 }
 @Test void diagnosticHistoryIsPagedAndDoesNotExposeResponseBodies()throws Exception{
  var invoice=sri.issue(company,issue());
  assertNull(sri.processing(company,invoice.id()).initiatedBy());
  db.update("INSERT INTO app.sri_attempts(company_id,invoice_id,phase,outcome,response_xml) VALUES(?,?,'RECEPTION','DEVUELTA',?)",company,invoice.id(),"<r><identificador>35</identificador><mensaje>PRIVATE-BUYER</mensaje><identificador>1799999999001</identificador><identificador>35</identificador></r>");
  db.update("INSERT INTO app.sri_attempts(company_id,invoice_id,phase,outcome,response_xml) VALUES(?,?,'TRANSPORT','RETRY_PENDING',NULL)",company,invoice.id());
  var newest=sri.attempts(company,invoice.id(),0,1).getFirst();assertFalse(newest.responseReadable());
  var previous=sri.attempts(company,invoice.id(),1,1).getFirst();assertTrue(previous.responseReadable());assertEquals(List.of("35"),previous.messageCodes());assertTrue(newest.id()>previous.id());
  assertTrue(sri.attempts(company,invoice.id(),2,1).isEmpty());
  assertThrows(IllegalArgumentException.class,()->sri.attempts(company,invoice.id(),-1,20));
  assertThrows(IllegalArgumentException.class,()->sri.attempts(company,invoice.id(),0,101));
  String route="/api/v1/companies/"+company+"/sri/invoices/"+invoice.id()+"/attempts";
  var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk()).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control","no-store")).andReturn().getResponse().getContentAsString();
  assertFalse(response.contains("PRIVATE-BUYER"));assertFalse(response.contains("1799999999001"));assertFalse(response.contains("response_xml"));
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route.replace(company.toString(),foreign.toString())).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
 }
 @Test void diagnosticsRejectOtherBranchesAndMissingPermission(){
  var invoice=sri.issue(company,issue());
  assertThrows(NotFoundException.class,()->sri.processing(foreign,invoice.id()));
  assertThrows(NotFoundException.class,()->sri.attempts(foreign,invoice.id(),0,20));
  UUID role=UUID.randomUUID();db.update("INSERT INTO app.roles(id,code,name) VALUES(?,?,?)",role,role.toString(),"SRI reader");
  db.update("INSERT INTO app.role_permissions SELECT ?,id FROM app.permissions WHERE code='sri:read'",role);
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);grants.assignRole(actor,company,role);grants.assignBranch(actor,company,secondBranch);
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->sri.attempts(company,invoice.id(),0,20));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->sri.processing(company,invoice.id()));
  grants.assignBranch(actor,company,branch);assertTrue(sri.attempts(company,invoice.id(),0,20).isEmpty());
  db.update("DELETE FROM app.role_permissions WHERE role_id=?",role);
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->sri.processing(company,invoice.id()));
 }
 @Test void processingMetadataPreservesActorAndAuthorization(){
  var invoice=sri.issue(company,issue());when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  sri.process(company,invoice.id());var metadata=sri.processing(company,invoice.id());
  assertEquals(actor,metadata.initiatedBy());assertNotNull(metadata.initiatedAt());assertEquals(invoice.accessKey(),metadata.authorizationNumber());assertNotNull(metadata.authorizedAt());
 }
 @Test void malformedHistoricDiagnosticCannotResolveExternalEntities(){
  var invoice=sri.issue(company,issue());
  db.update("INSERT INTO app.sri_attempts(company_id,invoice_id,phase,outcome,response_xml) VALUES(?,?,'AUTHORIZATION','PENDING',?)",company,invoice.id(),"<!DOCTYPE r [<!ENTITY ex SYSTEM 'http://127.0.0.1:9/private'>]><r><identificador>&ex;</identificador></r>");
  var attempt=sri.attempts(company,invoice.id(),0,20).getFirst();assertFalse(attempt.responseReadable());assertTrue(attempt.messageCodes().isEmpty());
 }
 @Test void pdfDownloadRequiresAuthorizationAndTenantAccess()throws Exception{
  var invoice=sri.issue(company,issue());String route="/api/v1/companies/"+company+"/sri/invoices/"+invoice.id()+"/ride.pdf";
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict());
  authenticate();sri.sign(company,invoice.id());
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  sri.queryAuthorization(company,invoice.id());
  byte[] bytes=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route).header("Authorization",bearer))
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType("application/pdf"))
    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header().string("Cache-Control","no-store")).andReturn().getResponse().getContentAsByteArray();
  try(var pdf=org.apache.pdfbox.Loader.loadPDF(bytes)){assertTrue(new org.apache.pdfbox.text.PDFTextStripper().getText(pdf).contains(invoice.accessKey()));}
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route.replace(company.toString(),foreign.toString())).header("Authorization",bearer)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNotFound());
  org.springframework.security.core.context.SecurityContextHolder.clearContext();
  org.springframework.security.test.context.TestSecurityContextHolder.clearContext();
  mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(route)).andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isUnauthorized());
 }
 String authorization(String key){
  String xml=db.queryForObject("SELECT generated_xml FROM app.electronic_invoices WHERE company_id=? AND sale_id=?",String.class,company,sale);
  return "<RespuestaAutorizacionComprobante><autorizaciones><autorizacion><estado>AUTORIZADO</estado><numeroAutorizacion>"+key+"</numeroAutorizacion><fechaAutorizacion>2026-10-18T12:00:00-05:00</fechaAutorizacion><ambiente>PRUEBAS</ambiente><comprobante><![CDATA["+xml+"]]></comprobante></autorizacion></autorizaciones></RespuestaAutorizacionComprobante>";
 }
 @Test void receptionAuthorizationAndReplayPreserveArtifacts(){
  var r=issue();var invoice=sri.issue(company,r);assertEquals(invoice.id(),sri.issue(company,r).id());
  when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("RECIBIDA","<estado>RECIBIDA</estado>"));
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("PENDING","<r/>"),new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  assertEquals("RECEIVED",sri.process(company,invoice.id()).status());assertEquals("AUTHORIZED",sri.process(company,invoice.id()).status());sri.process(company,invoice.id());
  verify(gateway,times(1)).receive(eq(1),anyString());verify(gateway,times(2)).authorize(1,invoice.accessKey());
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
  assertThrows(NotFoundException.class,()->sri.configure(foreign,branch,new Config(1,"001","Quito","Quito",false,"1792146739001",FiscalProfile.GENERAL_NON_SPECIAL_NON_WITHHOLDING,LocalDate.of(2000,1,1),null)));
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
 @Test void crashAfterDispatchPreservesSignatureAndQueriesBeforeAnyResend(){
  var invoice=sri.issue(company,issue());clearInvocations(signer);
  when(gateway.receive(eq(1),anyString())).thenThrow(new AssertionError("Simulated process interruption"));
  assertThrows(AssertionError.class,()->sri.process(company,invoice.id()));
  assertEquals("SIGNED",sri.get(company,invoice.id()).status());
  String signed=sri.artifact(company,invoice.id(),Artifact.SIGNED);
  assertEquals(0,sri.get(company,invoice.id()).attempts());
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  assertEquals("AUTHORIZED",sri.process(company,invoice.id()).status());
  assertEquals(signed,sri.artifact(company,invoice.id(),Artifact.SIGNED));
  verify(signer,times(1)).sign(anyString(),any(byte[].class),any(char[].class));
  verify(gateway,times(1)).receive(eq(1),anyString());
  assertEquals(invoice.accessKey(),db.queryForObject("SELECT authorization_number FROM app.electronic_invoices WHERE id=?",String.class,invoice.id()));
  assertNotNull(db.queryForObject("SELECT authorized_at FROM app.electronic_invoices WHERE id=?",java.time.OffsetDateTime.class,invoice.id()));
 }
 @Test void offlineSigningAndQueryNeverSubmitAnInvoice(){
  var invoice=sri.issue(company,issue());
  assertEquals("SIGNED",sri.sign(company,invoice.id()).status());verifyNoInteractions(gateway);
  assertEquals("SIGNED",sri.queryAuthorization(company,invoice.id()).status());
  verify(gateway,never()).receive(anyInt(),anyString());
  assertNull(db.queryForObject("SELECT processing_started_by FROM app.electronic_invoices WHERE id=?",UUID.class,invoice.id()));
  assertNull(sri.get(company,invoice.id()).nextAttempt());
 }
 @Test void matchingNumberWithAlteredInvoiceNeverAuthorizes(){
  var invoice=sri.issue(company,issue());sri.sign(company,invoice.id());
  String response=authorization(invoice.accessKey()).replace("<importeTotal>10.00</importeTotal>","<importeTotal>11.00</importeTotal>");
  assertNotEquals(authorization(invoice.accessKey()),response);
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",response));
  assertEquals("RETRY_PENDING",sri.queryAuthorization(company,invoice.id()).status());
  assertThrows(NotFoundException.class,()->sri.artifact(company,invoice.id(),Artifact.AUTHORIZATION));
  verify(gateway,never()).receive(anyInt(),anyString());
 }
 @Test void whitespaceAddedToSignedInvoiceNeverAuthorizes(){
  var invoice=sri.issue(company,issue());sri.sign(company,invoice.id());
  String response=authorization(invoice.accessKey()).replace("<infoTributaria>","\n<infoTributaria>");
  assertNotEquals(authorization(invoice.accessKey()),response);
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",response));
  assertEquals("RETRY_PENDING",sri.queryAuthorization(company,invoice.id()).status());
  assertThrows(NotFoundException.class,()->sri.artifact(company,invoice.id(),Artifact.AUTHORIZATION));
  verify(gateway,never()).receive(anyInt(),anyString());
 }
 @Test void processingInstructionAddedToSignedInvoiceNeverAuthorizes(){
  var invoice=sri.issue(company,issue());sri.sign(company,invoice.id());
  String response=authorization(invoice.accessKey()).replace("<infoTributaria>","<?altered data?><infoTributaria>");
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",response));
  assertEquals("RETRY_PENDING",sri.queryAuthorization(company,invoice.id()).status());
  assertThrows(NotFoundException.class,()->sri.artifact(company,invoice.id(),Artifact.AUTHORIZATION));
 }
 @Test void coherentNegativeAuthorizationIsTerminalAndAudited(){
  var invoice=sri.issue(company,issue());sri.sign(company,invoice.id());
  String response=authorization(invoice.accessKey()).replace("AUTORIZADO","NO AUTORIZADO")
    .replace("<numeroAutorizacion>"+invoice.accessKey()+"</numeroAutorizacion>","")
    .replace("<RespuestaAutorizacionComprobante>","<RespuestaAutorizacionComprobante><claveAccesoConsultada>"+invoice.accessKey()+"</claveAccesoConsultada>");
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("NO AUTORIZADO",response));
  assertEquals("REJECTED",sri.queryAuthorization(company,invoice.id()).status());
  assertEquals(response,sri.artifact(company,invoice.id(),Artifact.AUTHORIZATION));
  assertEquals(actor,db.queryForObject("SELECT actor_id FROM app.audit_events WHERE company_id=? AND entity_id=? AND operation='sri.rejected'",UUID.class,company,invoice.id()));
  verify(gateway,never()).receive(anyInt(),anyString());
 }
 @Test void workerAttributesAuthorizationToInitiatorInsteadOfInvoiceCreator(){
  var invoice=sri.issue(company,issue());
  var initiator=users.saveAndFlush(new ec.com.prograwebs.facturacion.security.domain.User(UUID.randomUUID()+"@example.test",passwords.encode("synthetic-only-password"),"Processing initiator"));
  memberships.saveAndFlush(new ec.com.prograwebs.facturacion.security.domain.UserCompanyAssignment(initiator.getId(),company));
  grants.assignAdministrator(initiator.getId(),company);
  org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(initiator.getId(),null,List.of()));
  when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("RECIBIDA","<estado>RECIBIDA</estado>"));
  assertEquals("RECEIVED",sri.process(company,invoice.id()).status());
  db.update("UPDATE app.electronic_invoices SET next_attempt=CURRENT_TIMESTAMP+interval '1 day' WHERE company_id<>?",company);
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO",authorization(invoice.accessKey())));
  org.springframework.security.core.context.SecurityContextHolder.clearContext();
  assertTrue(sri.processDue());
  assertEquals(initiator.getId(),db.queryForObject("SELECT actor_id FROM app.audit_events WHERE company_id=? AND entity_id=? AND operation='sri.authorized'",UUID.class,company,invoice.id()));
  assertEquals(initiator.getId(),db.queryForObject("SELECT processing_started_by FROM app.electronic_invoices WHERE id=?",UUID.class,invoice.id()));
 }
 @Test void concurrentProcessingSignsAndReceivesOnlyOnce()throws Exception{
  var invoice=sri.issue(company,issue());clearInvocations(signer);
  when(gateway.receive(eq(1),anyString())).thenReturn(new SriGateway.Reply("RECIBIDA","<estado>RECIBIDA</estado>"));
  var start=new CountDownLatch(1);
  try(var pool=Executors.newFixedThreadPool(2)){
   Callable<String> call=()->{authenticate();start.await();return sri.process(company,invoice.id()).status();};
   var first=pool.submit(call);var second=pool.submit(call);start.countDown();
   assertEquals("RECEIVED",first.get(20,TimeUnit.SECONDS));assertEquals("RECEIVED",second.get(20,TimeUnit.SECONDS));
  }
  verify(signer,times(1)).sign(anyString(),any(byte[].class),any(char[].class));
  verify(gateway,times(1)).receive(eq(1),anyString());
 }
 @Test void negativeReplyForAnotherKeyCannotPermanentlyRejectInvoice(){
  var invoice=sri.issue(company,issue());sri.sign(company,invoice.id());
  String response=authorization(invoice.accessKey()).replace("AUTORIZADO","RECHAZADO")
    .replace("<RespuestaAutorizacionComprobante>","<RespuestaAutorizacionComprobante><claveAccesoConsultada>"+"0".repeat(49)+"</claveAccesoConsultada>");
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("RECHAZADO",response));
  assertEquals("RETRY_PENDING",sri.queryAuthorization(company,invoice.id()).status());
  assertThrows(NotFoundException.class,()->sri.artifact(company,invoice.id(),Artifact.AUTHORIZATION));
  verify(gateway,never()).receive(anyInt(),anyString());
 }
 @Test void missingEvidenceNeverAuthorizes(){
  var invoice=sri.issue(company,issue());sri.sign(company,invoice.id());
  when(gateway.authorize(1,invoice.accessKey())).thenReturn(new SriGateway.Reply("AUTORIZADO","<autorizacion><estado>AUTORIZADO</estado><numeroAutorizacion>"+invoice.accessKey()+"</numeroAutorizacion></autorizacion>"));
  assertEquals("RETRY_PENDING",sri.queryAuthorization(company,invoice.id()).status());
  verify(gateway,never()).receive(anyInt(),anyString());
 }
}
