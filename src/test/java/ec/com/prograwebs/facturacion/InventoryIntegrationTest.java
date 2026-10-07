package ec.com.prograwebs.facturacion;
import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import static ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.catalog.application.CatalogService;
import ec.com.prograwebs.facturacion.inventory.application.InventoryService;
import ec.com.prograwebs.facturacion.common.exception.*;
import java.math.*;import java.util.*;import java.util.concurrent.*;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class InventoryIntegrationTest extends ErpIntegrationSupport {
 @Autowired CatalogService catalog;@Autowired InventoryService inventory;UUID warehouse,target,product;
 @BeforeEach void inventoryFixture(){
  var c=catalog.saveLookup(company,LookupKind.categories,null,new LookupRequest("C","Category",true));
  var u=catalog.saveLookup(company,LookupKind.units,null,new LookupRequest("U","Unit",true));
  product=catalog.saveProduct(company,null,new ProductRequest("SKU","Stock",ProductKind.PRODUCT,c.id(),u.id(),BigDecimal.TEN,List.of(),true,0)).id();
  warehouse=inventory.create(company,new WarehouseRequest(branch,"W1","Main",true)).id();
  target=inventory.create(company,new WarehouseRequest(secondBranch,"W2","Other",true)).id();
 }
 Adjustment movement(UUID key,String delta){return new Adjustment(key,product,new BigDecimal(delta),new BigDecimal("3"),"Test adjustment");}
 @Test void transferAndKardexReconcile(){
  inventory.adjust(company,warehouse,movement(UUID.randomUUID(),"10"));
  var transfer=new Transfer(UUID.randomUUID(),warehouse,target,product,new BigDecimal("4"),"Transfer");
  var first=inventory.transfer(company,transfer);var repeat=inventory.transfer(company,transfer);
  assertEquals(first,repeat);assertEquals(2,first.size());
  assertEquals(0,new BigDecimal("6").compareTo(inventory.stocks(company,warehouse,0,20).getFirst().quantity()));
  assertEquals(0,new BigDecimal("4").compareTo(inventory.stocks(company,target,0,20).getFirst().quantity()));
  var ledger=inventory.kardex(company,warehouse,product,0,20);
  assertEquals(0,new BigDecimal("6").compareTo(ledger.stream().map(Movement::quantity).reduce(BigDecimal.ZERO,BigDecimal::add)));
 }
 @Test void retryDoesNotDuplicateAndChangedPayloadConflicts(){
  UUID key=UUID.randomUUID();var first=inventory.adjust(company,warehouse,movement(key,"10"));
  assertEquals(first,inventory.adjust(company,warehouse,movement(key,"10")));
  assertThrows(ConflictException.class,()->inventory.adjust(company,warehouse,movement(key,"11")));
  assertEquals(1,inventory.kardex(company,warehouse,product,0,20).size());
 }
 @Test void concurrentIssuesNeverProduceNegativeStock()throws Exception{
  inventory.adjust(company,warehouse,movement(UUID.randomUUID(),"10"));
  var start=new CountDownLatch(1);
  try(var pool=Executors.newFixedThreadPool(2)){
   Callable<Boolean> issue=()->{authenticate();start.await();try{inventory.adjust(company,warehouse,movement(UUID.randomUUID(),"-7"));return true;}catch(ConflictException expected){return false;}finally{org.springframework.security.core.context.SecurityContextHolder.clearContext();}};
   var a=pool.submit(issue);var b=pool.submit(issue);start.countDown();assertNotEquals(a.get(15,TimeUnit.SECONDS),b.get(15,TimeUnit.SECONDS));
  }
  assertEquals(0,new BigDecimal("3").compareTo(inventory.stocks(company,warehouse,0,20).getFirst().quantity()));
 }
 @Test void insufficientTransferRollsBackBothSides(){
  inventory.adjust(company,warehouse,movement(UUID.randomUUID(),"2"));
  assertThrows(ConflictException.class,()->inventory.transfer(company,new Transfer(UUID.randomUUID(),warehouse,target,product,BigDecimal.TEN,"Invalid")));
  assertTrue(inventory.stocks(company,target,0,20).isEmpty());
 }
 @Test void companiesAndBranchesAreIsolated()throws Exception{
  mvc.perform(get("/api/v1/companies/"+foreign+"/inventory/warehouses/"+warehouse+"/stock").header("Authorization",bearer)).andExpect(status().isNotFound());
  authenticate(); // MockMvc correctly clears the request security context when its request ends.
  UUID role=UUID.randomUUID();db.update("INSERT INTO app.roles(id,code,name) VALUES (?,?,?)",role,role.toString(),"Scoped");
  db.update("INSERT INTO app.role_permissions SELECT ?,id FROM app.permissions WHERE code IN ('inventory:read','inventory:write')",role);
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);grants.assignRole(actor,company,role);grants.assignBranch(actor,company,branch);
  assertDoesNotThrow(()->inventory.stocks(company,warehouse,0,20));
  assertThrows(org.springframework.security.access.AccessDeniedException.class,()->inventory.stocks(company,target,0,20));
 }
}
