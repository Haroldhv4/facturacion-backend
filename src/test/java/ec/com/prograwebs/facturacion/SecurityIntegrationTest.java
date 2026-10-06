package ec.com.prograwebs.facturacion;

import ec.com.prograwebs.facturacion.company.domain.Company;
import ec.com.prograwebs.facturacion.company.domain.Branch;
import ec.com.prograwebs.facturacion.company.infrastructure.CompanyRepository;
import ec.com.prograwebs.facturacion.company.infrastructure.BranchRepository;
import ec.com.prograwebs.facturacion.security.domain.*;
import ec.com.prograwebs.facturacion.security.infrastructure.*;
import ec.com.prograwebs.facturacion.security.application.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest extends PostgresTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired CompanyRepository companies;
    @Autowired BranchRepository branches;
    @Autowired UserCompanyRepository members;
    @Autowired UserBranchRepository branchMembers;
    @Autowired AccessRepository grants;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    @Autowired JdbcTemplate jdbc;
    User user;
    Company own, foreign;
    String bearer;
    final String password="test-only-password-123";

    @BeforeEach void setup() {
        String unique=UUID.randomUUID().toString();
        user=users.saveAndFlush(new User(unique+"@example.test",encoder.encode(password),"Test"));
        own=companies.saveAndFlush(new Company(unique.substring(0,13),"Own",null));
        foreign=companies.saveAndFlush(new Company(unique.substring(14,27),"Foreign",null));
        members.saveAndFlush(new UserCompanyAssignment(user.getId(),own.getId()));
        grants.assignAdministrator(user.getId(),own.getId());
        bearer="Bearer "+tokens.login(user.getEmail(),password).accessToken();
    }
    @Test void anonymousAndBasicAreRejected() throws Exception {
        mvc.perform(get("/api/v1/companies/"+own.getId())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/companies/"+own.getId()).header("Authorization","Basic "+
            java.util.Base64.getEncoder().encodeToString((user.getEmail()+":"+password).getBytes())))
            .andExpect(status().isUnauthorized());
    }
    @Test void companyIsolationForReadListAndWrite() throws Exception {
        mvc.perform(get("/api/v1/companies/"+own.getId()).header("Authorization",bearer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(own.getId().toString()));
        mvc.perform(get("/api/v1/companies/"+foreign.getId()).header("Authorization",bearer))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/companies/"+foreign.getId()+"/branches").header("Authorization",bearer))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/companies/"+foreign.getId()+"/branches").header("Authorization",bearer)
            .contentType("application/json").content("{\"code\":\"001\",\"name\":\"Forbidden\"}"))
            .andExpect(status().isNotFound());
        assertTrue(branches.findAllByCompanyIdOrderByCode(foreign.getId()).isEmpty());
    }
    @Test void membershipDoesNotGrantPermissions() throws Exception {
        members.saveAndFlush(new UserCompanyAssignment(user.getId(),foreign.getId()));
        mvc.perform(get("/api/v1/companies/"+foreign.getId()).header("Authorization",bearer))
            .andExpect(status().isForbidden());
    }
    @Test void cannotCreateUsersInAnotherCompany() throws Exception {
        mvc.perform(post("/api/v1/users").header("Authorization",bearer).contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("email","victim@example.test","password",password,
                "fullName","Victim","companyId",foreign.getId())))).andExpect(status().isNotFound());
        assertFalse(users.existsByEmailIgnoreCase("victim@example.test"));
    }
    @Test void refreshRotatesAndReplayRevokesFamily() {
        var first=tokens.login(user.getEmail(),password);
        var second=tokens.refresh(first.refreshToken());
        assertNotEquals(first.accessToken(),second.accessToken());
        var sessions=new SessionRepository(jdbc);
        assertTrue(sessions.authenticate(TokenService.hash(first.accessToken())).isEmpty());
        assertTrue(sessions.authenticate(TokenService.hash(second.accessToken())).isPresent());
        assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
            () -> tokens.refresh(first.refreshToken()));
        assertTrue(sessions.authenticate(TokenService.hash(second.accessToken())).isEmpty());
    }
    @Test void logoutRevokesAccessAndRefresh() throws Exception {
        var pair=tokens.login(user.getEmail(),password);
        mvc.perform(post("/api/v1/auth/logout").header("Authorization","Bearer "+pair.accessToken()))
            .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/companies/"+own.getId()).header("Authorization","Bearer "+pair.accessToken()))
            .andExpect(status().isUnauthorized());
        assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
            () -> tokens.refresh(pair.refreshToken()));
    }
    @Test void disabledUserLosesExistingSession() throws Exception {
        jdbc.update("UPDATE app.users SET status='INACTIVE' WHERE id=?",user.getId());
        mvc.perform(get("/api/v1/companies/"+own.getId()).header("Authorization",bearer))
            .andExpect(status().isUnauthorized());
        assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
            () -> tokens.login(user.getEmail(),password));
    }
    @Test void badLoginAndMalformedTokensAreRejected() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("email",user.getEmail(),"password","incorrect"))))
            .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh").contentType("application/json").content("{\"refreshToken\":\"bad\"}"))
            .andExpect(status().isBadRequest());
    }
    @Test void embeddedIdentifiersRoundTrip() {
        var id=new UserCompanyAssignment.UserCompanyId(user.getId(),own.getId());
        assertTrue(members.findById(id).isPresent());
        assertTrue(members.existsByIdUserIdAndIdCompanyId(user.getId(),own.getId()));
        var branch=branches.saveAndFlush(new Branch(own,"001","Main",null));
        branchMembers.saveAndFlush(new UserBranchAssignment(user.getId(),branch.getId(),own.getId()));
        assertTrue(branchMembers.findById(new UserBranchAssignment.UserBranchId(user.getId(),branch.getId())).isPresent());
    }
    @Test void emailUniquenessEnforcedByDatabase() {
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
            jdbc.update("""
            INSERT INTO app.users(id,email,password_hash,full_name,status,created_at,updated_at)
            VALUES (?,?,?,'Duplicate','ACTIVE',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)
            """, UUID.randomUUID(),user.getEmail().toUpperCase(java.util.Locale.ROOT),encoder.encode(password)));
    }
    @Test void authorizedBranchCreationIsAudited() throws Exception {
        mvc.perform(post("/api/v1/companies/"+own.getId()+"/branches").header("Authorization",bearer)
            .contentType("application/json").content("{\"code\":\"001\",\"name\":\"Main\"}"))
            .andExpect(status().isCreated());
        assertEquals(1,jdbc.queryForObject("SELECT count(*) FROM app.audit_events WHERE actor_id=? AND company_id=? AND operation='branch.create'",
            Integer.class,user.getId(),own.getId()));
    }

    @Test void branchAssignmentCannotCrossCompanies() {
        var branch=branches.saveAndFlush(new Branch(foreign,"001","Other",null));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
            branchMembers.saveAndFlush(new UserBranchAssignment(user.getId(),branch.getId(),own.getId())));
        assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
            branchMembers.saveAndFlush(new UserBranchAssignment(user.getId(),branch.getId(),foreign.getId())));
    }

    @Test void expiredAccessIsRejected() throws Exception {
        jdbc.update("UPDATE app.auth_sessions SET access_expires_at=CURRENT_TIMESTAMP-INTERVAL '1 second' WHERE user_id=?",user.getId());
        mvc.perform(get("/api/v1/companies/"+own.getId()).header("Authorization",bearer))
            .andExpect(status().isUnauthorized());
    }

    @Test void legacyGlobalRoleDoesNotAuthorizeCompany() throws Exception {
        members.saveAndFlush(new UserCompanyAssignment(user.getId(),foreign.getId()));
        jdbc.update("INSERT INTO app.user_roles(user_id,role_id) SELECT ?,id FROM app.roles WHERE code='COMPANY_ADMIN'",user.getId());
        mvc.perform(get("/api/v1/companies/"+foreign.getId()).header("Authorization",bearer))
            .andExpect(status().isForbidden());
    }

    @Test void concurrentRefreshHasOneWinnerAndRevokesReplayedFamily() throws Exception {
        var pair=tokens.login(user.getEmail(),password);
        var start=new java.util.concurrent.CountDownLatch(1);
        try (var pool=java.util.concurrent.Executors.newFixedThreadPool(2)) {
            java.util.concurrent.Callable<Boolean> attempt=() -> {
                start.await();
                try { tokens.refresh(pair.refreshToken()); return true; }
                catch (org.springframework.security.authentication.BadCredentialsException expected) { return false; }
            };
            var a=pool.submit(attempt); var b=pool.submit(attempt); start.countDown();
            assertNotEquals(a.get(15,java.util.concurrent.TimeUnit.SECONDS),b.get(15,java.util.concurrent.TimeUnit.SECONDS));
            assertTrue(jdbc.queryForObject("SELECT revoked FROM app.auth_sessions s JOIN app.refresh_tokens r ON r.session_id=s.id WHERE r.token_hash=?",
                Boolean.class,TokenService.hash(pair.refreshToken())));
        }
    }

    @Test void openApiAvailableAndIncludesContracts() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/v1/auth/login']").exists())
            .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test void contextsOnlyExposeMemberships() throws Exception {
        mvc.perform(get("/api/v1/me/companies").header("Authorization",bearer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].id").value(own.getId().toString()));
    }

    @Test void roleCannotBeAssignedToNonMember() throws Exception {
        mvc.perform(put("/api/v1/companies/"+foreign.getId()+"/members/"+user.getId()+"/roles")
            .header("Authorization",bearer).contentType("application/json").content("{\"roleCode\":\"COMPANY_ADMIN\"}"))
            .andExpect(status().isNotFound());
    }

    @Test void loginAttemptsArePersistedAcrossFailedTransactions() throws Exception {
        for (int i=0;i<10;i++) {
            assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
                () -> tokens.login(user.getEmail(),"wrong-password"));
        }
        mvc.perform(post("/api/v1/auth/login").contentType("application/json")
            .content(json.writeValueAsString(java.util.Map.of("email",user.getEmail(),"password",password))))
            .andExpect(status().isTooManyRequests());
        jdbc.update("UPDATE app.login_attempts SET expires_at=CURRENT_TIMESTAMP-INTERVAL '1 second' WHERE identity_hash=?",
            TokenService.hash(user.getEmail()));
        assertNotNull(tokens.login(user.getEmail(),password));
    }

    @Test void unauthorizedErrorsUseApiContract() throws Exception {
        mvc.perform(get("/api/v1/companies/"+own.getId())).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401)).andExpect(jsonPath("$.timestamp").exists());
    }

    @Test void lastAdministratorCannotBeRemoved() throws Exception {
        mvc.perform(delete("/api/v1/companies/"+own.getId()+"/members/"+user.getId()+"/roles/COMPANY_ADMIN")
            .header("Authorization",bearer)).andExpect(status().isConflict());
        assertTrue(grants.hasPermission(user.getId(),own.getId(),"user:manage"));
    }

    @Test void revokedRoleImmediatelyStopsAccess() throws Exception {
        var other=users.saveAndFlush(new User(UUID.randomUUID()+"@example.test",encoder.encode(password),"Other"));
        members.saveAndFlush(new UserCompanyAssignment(other.getId(),own.getId()));
        grants.assignAdministrator(other.getId(),own.getId());
        mvc.perform(delete("/api/v1/companies/"+own.getId()+"/members/"+user.getId()+"/roles/COMPANY_ADMIN")
            .header("Authorization",bearer)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/companies/"+own.getId()).header("Authorization",bearer)).andExpect(status().isForbidden());
    }

    @Test void memberAndAuditListsAreBoundedAndIsolated() throws Exception {
        mvc.perform(get("/api/v1/companies/"+own.getId()+"/members?size=1").header("Authorization",bearer))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1))
            .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
        mvc.perform(get("/api/v1/companies/"+own.getId()+"/branches?size=101").header("Authorization",bearer))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/companies/"+foreign.getId()+"/audit").header("Authorization",bearer))
            .andExpect(status().isNotFound());
    }

    @Test void apiRejectsForeignBranchAssignment() throws Exception {
        var branch=branches.saveAndFlush(new Branch(foreign,"001","Other",null));
        mvc.perform(put("/api/v1/companies/"+own.getId()+"/members/"+user.getId()+"/branches/"+branch.getId())
            .header("Authorization",bearer)).andExpect(status().isNotFound());
    }

    @Test void corsAllowsOnlyConfiguredOrigin() throws Exception {
        mvc.perform(options("/api/v1/companies/"+own.getId()).header("Origin","http://localhost:5173")
            .header("Access-Control-Request-Method","GET").header("Access-Control-Request-Headers","Authorization"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"))
            .andExpect(header().doesNotExist("Access-Control-Allow-Credentials"));
        mvc.perform(options("/api/v1/companies/"+own.getId()).header("Origin","https://untrusted.example")
            .header("Access-Control-Request-Method","GET"))
            .andExpect(status().isForbidden()).andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test void managerCannotGrantPermissionsTheyDoNotHold() throws Exception {
        UUID role=UUID.randomUUID();
        jdbc.update("INSERT INTO app.roles(id,code,name) VALUES (?,?,?)",role,role.toString(),"Limited manager");
        jdbc.update("INSERT INTO app.role_permissions(role_id,permission_id) SELECT ?,id FROM app.permissions WHERE code='user:manage'",role);
        jdbc.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",user.getId(),own.getId());
        grants.assignRole(user.getId(),own.getId(),role);
        mvc.perform(put("/api/v1/companies/"+own.getId()+"/members/"+user.getId()+"/roles")
            .header("Authorization",bearer).contentType("application/json").content("{\"roleCode\":\"COMPANY_ADMIN\"}"))
            .andExpect(status().isForbidden());
        assertFalse(grants.hasPermission(user.getId(),own.getId(),"company:read"));
    }
}
