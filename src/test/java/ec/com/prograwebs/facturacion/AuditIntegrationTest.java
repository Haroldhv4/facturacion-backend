package ec.com.prograwebs.facturacion;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;
import ec.com.prograwebs.facturacion.security.application.MembershipService;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;
import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class AuditIntegrationTest extends ErpIntegrationSupport {
 @Autowired MembershipService membershipsService;@Autowired OperationRepository operations;
 @Test void auditorCannotSeeUnassignedBranchAndDetailsArePreserved(){
  operations.audit(actor,company,branch,"test.own",UUID.randomUUID(),Map.of("before",1,"after",2));
  operations.audit(actor,company,secondBranch,"test.other",UUID.randomUUID(),Map.of("sensitive",true));
  db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",actor,company);grants.assignRole(actor,company,grants.role("AUDITOR").orElseThrow());grants.assignBranch(actor,company,branch);
  var result=membershipsService.audit(company,0,100);assertTrue(result.content().stream().noneMatch(e->e.operation().equals("test.other")));var own=result.content().stream().filter(e->e.operation().equals("test.own")).findFirst().orElseThrow();assertEquals(branch,own.branchId());assertEquals(2,own.details().get("after"));
 }
}
