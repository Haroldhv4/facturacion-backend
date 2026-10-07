package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.company.application.CompanyService;
import ec.com.prograwebs.facturacion.company.api.OrganizationUpdates.*;
import ec.com.prograwebs.facturacion.company.domain.*;
import ec.com.prograwebs.facturacion.security.application.InvitationService;
import ec.com.prograwebs.facturacion.security.domain.User;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.*;import static org.junit.jupiter.api.Assertions.*;
class OrganizationLifecycleTest extends ErpIntegrationSupport {
 @Autowired CompanyService organization;@Autowired InvitationService invitations;
 @Autowired ec.com.prograwebs.facturacion.security.application.AccountService account;
 @Test void inactiveCompanyRejectsBusinessAccessAndOwnerCanReactivate(){
  var result=organization.updateCompany(company,new CompanyUpdate("Updated",null,CompanyStatus.INACTIVE,0));assertEquals(1,result.version());
  assertThrows(NotFoundException.class,()->organization.getCompany(company));assertEquals("INACTIVE",organization.management(company).status());
  assertThrows(ConflictException.class,()->organization.updateCompany(company,new CompanyUpdate("Stale",null,CompanyStatus.ACTIVE,0)));
  assertEquals("ACTIVE",organization.updateCompany(company,new CompanyUpdate("Updated",null,CompanyStatus.ACTIVE,1)).status());
  assertThrows(NotFoundException.class,()->organization.management(foreign));
 }
 @Test void branchChangesAreScopedAndVersioned(){
  assertEquals("INACTIVE",organization.updateBranch(company,branch,new BranchUpdate("Closed","Quito",BranchStatus.INACTIVE,0)).status());
  assertThrows(ConflictException.class,()->organization.updateBranch(company,branch,new BranchUpdate("Stale",null,BranchStatus.ACTIVE,0)));
  assertThrows(NotFoundException.class,()->organization.updateBranch(company,UUID.randomUUID(),new BranchUpdate("Missing",null,BranchStatus.ACTIVE,0)));
 }
 @Test void invitationRequiresMatchingIdentityAndDoesNotGrantRoles(){
  var other=users.saveAndFlush(new User(UUID.randomUUID()+"@example.test",passwords.encode("synthetic-password"),"Invited"));
  var id=invitations.invite(company,other.getEmail());assertThrows(NotFoundException.class,()->invitations.accept(id));
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(other.getId(),null,List.of()));
  assertEquals(id,invitations.list(0,20).getFirst().id());invitations.accept(id);invitations.accept(id);assertTrue(grants.isMember(other.getId(),company));assertTrue(grants.permissions(other.getId(),company).isEmpty());
  authenticate();account.removeMember(company,other.getId());
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(other.getId(),null,List.of()));
  assertThrows(NotFoundException.class,()->invitations.accept(id));assertFalse(grants.isMember(other.getId(),company));
 }
 @Test void revokedInvitationCannotBeAccepted(){
  String email=users.findById(actor).orElseThrow().getEmail();var id=invitations.invite(company,email);invitations.revoke(company,id);assertThrows(NotFoundException.class,()->invitations.accept(id));
 }
}
