package ec.com.prograwebs.facturacion;
import org.junit.jupiter.params.ParameterizedTest;import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
class OperationalAuthorizationTest extends CommercialTestSupport {
 @ParameterizedTest @ValueSource(strings={"/catalog/products","/suppliers","/inventory/warehouses?branchId=BRANCH","/documents?branchId=BRANCH&kind=SALE","/payments/methods","/reports/totals?branchId=BRANCH&kind=SALE&from=2026-01-01&to=2026-01-02","/sri/invoices?branchId=BRANCH"})
 void membershipAloneDoesNotAuthorizeAnyOperationalModule(String path)throws Exception{
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);SecurityContextHolder.clearContext();
  mvc.perform(get("/api/v1/companies/"+company+path.replace("BRANCH",branch.toString())).header("Authorization",bearer)).andExpect(status().isForbidden());
 }
}
