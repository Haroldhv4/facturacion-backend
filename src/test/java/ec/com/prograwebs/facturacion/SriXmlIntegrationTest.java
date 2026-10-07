package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.sri.domain.*;
import ec.com.prograwebs.facturacion.sri.infrastructure.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SriXmlIntegrationTest extends CommercialTestSupport {
 @Test void domesticInvoicePassesOfficialSchemaAndEscapesText(){
  var p=catalog.get(company,product);
  var tax=catalog.createTax(company,new TaxRequest("ZERO","IVA zero","2","0",BigDecimal.ZERO,LocalDate.of(2000,1,1),null));
  catalog.saveProduct(company,product,new ProductRequest(p.sku(),"Item & <special>",p.kind(),p.categoryId(),p.unitId(),p.price(),List.of(tax.id()),true,p.version()));
  inventory.adjust(company,warehouse,new Adjustment(UUID.randomUUID(),product,BigDecimal.TEN,BigDecimal.ONE,"Opening"));
  var sale=documents.create(company,request(Kind.SALE,"1"));sale=documents.confirm(company,sale.id(),new Action(UUID.randomUUID()));
  String key=AccessKey.invoice(sale.documentDate(),"1792146739001",1,"001","001",1,"12345678");
  var issuer=new Issuer("1792146739001","Test & Co",null,"Quito","Quito","001","001",false,"1792146739001");
  String xml=new InvoiceXml().generate(sale,issuer,1,1,key,"01");
  assertTrue(xml.contains("Item &amp; &lt;special&gt;"));assertTrue(xml.contains("RUC Proveedor"));SecureXml.validateInvoice(xml);
 }
}
