package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.report.application.ReportService;
import ec.com.prograwebs.facturacion.report.api.ReportContracts.DocumentKind;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import org.junit.jupiter.api.*;import org.springframework.beans.factory.annotation.Autowired;
import java.math.BigDecimal;import java.time.LocalDate;import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class ReportIntegrationTest extends CommercialTestSupport {
 @Autowired ReportService reports;
 @Test void aggregatesMatchPostedDocumentsAndStock(){
  inventory.adjust(company,warehouse,new Adjustment(UUID.randomUUID(),product,BigDecimal.TEN,BigDecimal.ONE,"Opening"));
  var sale=documents.create(company,request(Kind.SALE,"2"));documents.confirm(company,sale.id(),new Action(UUID.randomUUID()));
  documents.create(company,request(Kind.SALE,"3"));var today=LocalDate.now();
  var total=reports.totals(company,branch,DocumentKind.SALE,today,today);assertEquals(1,total.documents());assertEquals(0,new BigDecimal("20").compareTo(total.total()));
  assertEquals(0,new BigDecimal("2").compareTo(reports.products(company,branch,DocumentKind.SALE,today,today,0,20).getFirst().quantity()));
  assertEquals(customer,reports.parties(company,branch,DocumentKind.SALE,today,today,0,20).getFirst().partyId());
  assertTrue(reports.taxes(company,branch,DocumentKind.SALE,today,today,0,20).isEmpty());
  assertEquals(0,new BigDecimal("8").compareTo(reports.stock(company,branch,0,20).getFirst().value()));
  assertEquals(0,reports.totals(company,secondBranch,DocumentKind.SALE,today,today).documents());
 }
 @Test void companyAndBranchAndDateRestrictionsAreEnforced(){
  var today=LocalDate.now();assertThrows(NotFoundException.class,()->reports.stock(foreign,branch,0,20));
  assertThrows(IllegalArgumentException.class,()->reports.totals(company,branch,DocumentKind.SALE,today.minusYears(2),today));
  UUID role=UUID.randomUUID();db.update("INSERT INTO app.roles(id,code,name) VALUES(?,?,?)",role,role.toString(),"Reporter");db.update("INSERT INTO app.role_permissions SELECT ?,id FROM app.permissions WHERE code='report:read'",role);
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);grants.assignRole(actor,company,role);grants.assignBranch(actor,company,branch);
  assertDoesNotThrow(()->reports.stock(company,branch,0,20));assertThrows(org.springframework.security.access.AccessDeniedException.class,()->reports.stock(company,secondBranch,0,20));
 }
}
