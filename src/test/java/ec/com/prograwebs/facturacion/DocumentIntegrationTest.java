package ec.com.prograwebs.facturacion;
import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import static ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import static ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.catalog.application.CatalogService;
import ec.com.prograwebs.facturacion.commercial.application.DocumentService;
import ec.com.prograwebs.facturacion.inventory.application.InventoryService;
import ec.com.prograwebs.facturacion.purchase.application.SupplierService;
import ec.com.prograwebs.facturacion.purchase.api.SupplierContracts;
import ec.com.prograwebs.facturacion.customer.application.CustomerService;
import ec.com.prograwebs.facturacion.customer.api.CustomerRequest;
import ec.com.prograwebs.facturacion.customer.domain.Customer;
import ec.com.prograwebs.facturacion.common.exception.*;
import java.math.*;import java.time.*;import java.util.*;import java.util.concurrent.*;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DocumentIntegrationTest extends CommercialTestSupport {
 @Test void purchasePartialReceiptsUpdateStockAndCosts(){
  var d=documents.create(company,request(Kind.PURCHASE,"10"));documents.confirm(company,d.id(),new Action(UUID.randomUUID()));
  var first=new Receive(UUID.randomUUID(),List.of(new ReceiptLine(d.lines().getFirst().id(),new BigDecimal("4"))));
  assertEquals("PARTIALLY_RECEIVED",documents.receive(company,d.id(),first).status());
  documents.receive(company,d.id(),first);assertEquals(0,new BigDecimal("4").compareTo(inventory.stocks(company,warehouse,0,20).getFirst().quantity()));
  assertEquals("RECEIVED",documents.receive(company,d.id(),new Receive(UUID.randomUUID(),List.of(new ReceiptLine(d.lines().getFirst().id(),new BigDecimal("6"))))).status());
  assertEquals(0,BigDecimal.TEN.compareTo(inventory.stocks(company,warehouse,0,20).getFirst().averageCost()));
 }
 @Test void concurrentReceiptsCannotExceedOrder()throws Exception{
  var d=documents.create(company,request(Kind.PURCHASE,"5"));documents.confirm(company,d.id(),new Action(UUID.randomUUID()));var start=new CountDownLatch(1);
  try(var pool=Executors.newFixedThreadPool(2)){
   Callable<Boolean> receive=()->{authenticate();start.await();try{documents.receive(company,d.id(),new Receive(UUID.randomUUID(),List.of(new ReceiptLine(d.lines().getFirst().id(),new BigDecimal("4")))));return true;}catch(ConflictException e){return false;}};
   var a=pool.submit(receive);var b=pool.submit(receive);start.countDown();assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
  }
  assertEquals(0,new BigDecimal("4").compareTo(inventory.stocks(company,warehouse,0,20).getFirst().quantity()));
 }
 @Test void quoteOrderSaleConversionPreservesSnapshotAndPostsOnce(){
  inventory.adjust(company,warehouse,new Adjustment(UUID.randomUUID(),product,BigDecimal.TEN,BigDecimal.ONE,"Opening"));
  var quote=documents.create(company,request(Kind.QUOTE,"2"));documents.confirm(company,quote.id(),new Action(UUID.randomUUID()));
  var conversion=new Conversion(UUID.randomUUID(),Kind.ORDER);var order=documents.convert(company,quote.id(),conversion);
  assertEquals(order.id(),documents.convert(company,quote.id(),conversion).id());
  documents.confirm(company,order.id(),new Action(UUID.randomUUID()));var sale=documents.convert(company,order.id(),new Conversion(UUID.randomUUID(),Kind.SALE));
  var confirm=new Action(UUID.randomUUID());documents.confirm(company,sale.id(),confirm);documents.confirm(company,sale.id(),confirm);
  assertEquals(0,new BigDecimal("8").compareTo(inventory.stocks(company,warehouse,0,20).getFirst().quantity()));
  assertEquals(quote.total(),documents.get(company,sale.id()).total());
 }
 @Test void failedSaleDoesNotConfirmOrPostStock(){
  var sale=documents.create(company,request(Kind.SALE,"1"));
  assertThrows(ConflictException.class,()->documents.confirm(company,sale.id(),new Action(UUID.randomUUID())));
  assertEquals("DRAFT",documents.get(company,sale.id()).status());assertTrue(inventory.stocks(company,warehouse,0,20).isEmpty());
 }
 @Test void foreignDocumentSupplierAndBranchAreDenied()throws Exception{
  var sale=documents.create(company,request(Kind.SALE,"1"));assertThrows(NotFoundException.class,()->documents.get(foreign,sale.id()));
  assertThrows(NotFoundException.class,()->suppliers.get(foreign,supplier));
  mvc.perform(get("/api/v1/companies/"+foreign+"/documents/"+sale.id()).header("Authorization",bearer)).andExpect(status().isNotFound());
  mvc.perform(get("/api/v1/companies/"+foreign+"/suppliers/"+supplier).header("Authorization",bearer)).andExpect(status().isNotFound());
 }
 @Test void invalidTransitionsAndCancellation(){
  var d=documents.create(company,request(Kind.QUOTE,"1"));assertThrows(ConflictException.class,()->documents.convert(company,d.id(),new Conversion(UUID.randomUUID(),Kind.SALE)));
  assertEquals("CANCELLED",documents.cancel(company,d.id(),new Action(UUID.randomUUID())).status());
  assertThrows(ConflictException.class,()->documents.confirm(company,d.id(),new Action(UUID.randomUUID())));
 }
}

