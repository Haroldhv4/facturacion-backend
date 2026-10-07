package ec.com.prograwebs.facturacion;
import org.junit.jupiter.api.Test;
import java.util.UUID;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.Kind;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
class CrossTenantIntegrationTest extends CommercialTestSupport {
 @Test void administratorOfBothCompaniesCannotSubstituteCompanyInResourceUrls()throws Exception{
  var doc=documents.create(company,request(Kind.SALE,"1"));
  db.update("INSERT INTO app.user_companies(user_id,company_id) VALUES(?,?)",actor,foreign);grants.assignAdministrator(actor,foreign);
  String prefix="/api/v1/companies/"+foreign;
  for(String path:new String[]{"/catalog/products/"+product,"/suppliers/"+supplier,"/documents/"+doc.id(),"/inventory/warehouses/"+warehouse+"/stock","/payments/documents/"+doc.id(),"/reports/inventory?branchId="+branch}){
   mvc.perform(get(prefix+path).header("Authorization",bearer)).andExpect(status().isNotFound());
  }
 }
}

