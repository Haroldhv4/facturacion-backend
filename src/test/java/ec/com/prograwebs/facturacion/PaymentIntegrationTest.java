package ec.com.prograwebs.facturacion;

import ec.com.prograwebs.facturacion.payment.application.PaymentService;
import ec.com.prograwebs.facturacion.payment.api.PaymentContracts.*;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.Adjustment;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;

class PaymentIntegrationTest extends CommercialTestSupport {
 @Autowired PaymentService payments;
 UUID method,sale;
 @BeforeEach void paymentFixture(){
  method=payments.createMethod(company,new MethodRequest("TEST","Test method","01",true)).id();
  inventory.adjust(company,warehouse,new Adjustment(UUID.randomUUID(),product,BigDecimal.TEN,BigDecimal.ONE,"Opening"));
  sale=documents.create(company,request(Kind.SALE,"1")).id();
  documents.confirm(company,sale,new Action(UUID.randomUUID()));
 }
 Pay pay(String amount){return new Pay(UUID.randomUUID(),method,new BigDecimal(amount),"test");}
 @Test void partialPaymentReplayAndReversalPreserveBalance(){
  var r=pay("4.00");var p=payments.pay(company,sale,r);
  assertEquals(p.id(),payments.pay(company,sale,r).id());
  assertEquals(0,new BigDecimal("6").compareTo(documents.get(company,sale).balance()));
  var reversal=new VoidPayment(UUID.randomUUID(),"Correction");
  payments.voidPayment(company,p.id(),reversal);payments.voidPayment(company,p.id(),reversal);
  assertEquals(0,BigDecimal.TEN.compareTo(documents.get(company,sale).balance()));
  assertThrows(ConflictException.class,()->payments.voidPayment(company,p.id(),new VoidPayment(UUID.randomUUID(),"Again")));
 }
 @Test void concurrentPaymentsCannotOverpay()throws Exception{
  var start=new CountDownLatch(1);
  try(var pool=Executors.newFixedThreadPool(2)){
   Callable<Boolean> task=()->{authenticate();start.await();try{payments.pay(company,sale,pay("7"));return true;}catch(ConflictException e){return false;}};
   var a=pool.submit(task);var b=pool.submit(task);start.countDown();
   assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
  }
  assertEquals(0,new BigDecimal("3").compareTo(documents.get(company,sale).balance()));
  assertEquals(1,payments.list(company,sale,0,20).size());
 }
 @Test void tenantAndMethodReferencesAreScoped(){
  var p=payments.pay(company,sale,pay("1"));
  assertThrows(NotFoundException.class,()->payments.list(foreign,sale,0,20));
  assertThrows(NotFoundException.class,()->payments.voidPayment(foreign,p.id(),new VoidPayment(UUID.randomUUID(),"Foreign")));
  assertThrows(NotFoundException.class,()->payments.pay(company,sale,new Pay(UUID.randomUUID(),UUID.randomUUID(),BigDecimal.ONE,null)));
  assertEquals(0,new BigDecimal("9").compareTo(documents.get(company,sale).balance()));
 }
 @Test void draftAndExcessPaymentsAreRejected(){
  var draft=documents.create(company,request(Kind.SALE,"1"));
  assertThrows(ConflictException.class,()->payments.pay(company,draft.id(),pay("1")));
  assertThrows(ConflictException.class,()->payments.pay(company,sale,pay("11")));
  assertEquals(0,BigDecimal.TEN.compareTo(documents.get(company,sale).balance()));
 }
}
