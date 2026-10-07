package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.security.application.AccountService;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;
import static org.junit.jupiter.api.Assertions.*;import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
class AccountIntegrationTest extends ErpIntegrationSupport {
 @Autowired AccountService account;
 @Test void passwordChangeRevokesSessionsAndOldCredentials()throws Exception{
  String email=users.findById(actor).orElseThrow().getEmail();account.password("only-testing-password","replacement-password-123");
  org.springframework.security.core.context.SecurityContextHolder.clearContext();
  mvc.perform(get("/api/v1/me/companies").header("Authorization",bearer)).andExpect(status().isUnauthorized());
  assertThrows(org.springframework.security.authentication.BadCredentialsException.class,()->tokens.login(email,"only-testing-password"));assertNotNull(tokens.login(email,"replacement-password-123").accessToken());
 }
 @Test void wrongPasswordCannotChangeCredential(){assertThrows(org.springframework.security.authentication.BadCredentialsException.class,()->account.password("wrong","replacement-password-123"));assertTrue(passwords.matches("only-testing-password",users.findById(actor).orElseThrow().getPasswordHash()));}
 @Test void sessionsAreSelfScopedAndRevocable()throws Exception{
  var sessions=account.sessions(0,20);assertEquals(1,sessions.size());assertThrows(NotFoundException.class,()->account.revoke(java.util.UUID.randomUUID()));account.revoke(sessions.getFirst().id());
  org.springframework.security.core.context.SecurityContextHolder.clearContext();
  mvc.perform(get("/api/v1/me/companies").header("Authorization",bearer)).andExpect(status().isUnauthorized());
 }
 @Test void roleTemplatesAreGranularAndLastAdminIsProtected(){
  var role=account.roles(company).stream().filter(r->r.code().equals("CASHIER")).findFirst().orElseThrow();assertTrue(role.permissions().contains("payment:write"));assertFalse(role.permissions().contains("branch:all"));assertFalse(role.permissions().contains("user:manage"));assertThrows(ConflictException.class,()->account.removeMember(company,actor));assertThrows(NotFoundException.class,()->account.roles(foreign));
 }
}

