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

abstract class CommercialTestSupport extends ErpIntegrationSupport {
 @Autowired CatalogService catalog;@Autowired InventoryService inventory;@Autowired DocumentService documents;
 @Autowired SupplierService suppliers;@Autowired CustomerService customers;
 UUID warehouse,product,customer,supplier;
 @BeforeEach void documentFixture(){
  var c=catalog.saveLookup(company,LookupKind.categories,null,new LookupRequest("C","Category",true));
  var u=catalog.saveLookup(company,LookupKind.units,null,new LookupRequest("U","Unit",true));
  product=catalog.saveProduct(company,null,new ProductRequest("SKU","Item",ProductKind.PRODUCT,c.id(),u.id(),BigDecimal.TEN,List.of(),true,0)).id();
  warehouse=inventory.create(company,new WarehouseRequest(branch,"W","Warehouse",true)).id();
  customer=customers.create(company,new CustomerRequest(Customer.PersonType.NATURAL,Customer.IdentificationType.RUC,"1799999999001","Customer",null,null,null,"Quito",Customer.Status.ACTIVE,0)).id();
  supplier=suppliers.save(company,null,new SupplierContracts.Request(Customer.IdentificationType.RUC,"1799999999002","Supplier",null,null,"Quito",true,0)).id();
 }
 Create request(Kind kind,String quantity){return new Create(UUID.randomUUID(),warehouse,kind,kind==Kind.PURCHASE?supplier:customer,LocalDate.now(),List.of(new LineRequest(product,new BigDecimal(quantity),BigDecimal.TEN,BigDecimal.ZERO)));}
}
