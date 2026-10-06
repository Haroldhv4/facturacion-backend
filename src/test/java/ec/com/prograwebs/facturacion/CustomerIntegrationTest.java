package ec.com.prograwebs.facturacion;

import ec.com.prograwebs.facturacion.company.domain.Company;
import ec.com.prograwebs.facturacion.company.infrastructure.CompanyRepository;
import ec.com.prograwebs.facturacion.security.domain.*;
import ec.com.prograwebs.facturacion.security.infrastructure.*;
import ec.com.prograwebs.facturacion.security.application.TokenService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CustomerIntegrationTest extends PostgresTestSupport {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired UserRepository users;
    @Autowired CompanyRepository companies;
    @Autowired UserCompanyRepository members;
    @Autowired AccessRepository grants;
    @Autowired PasswordEncoder encoder;
    @Autowired TokenService tokens;
    String base,otherBase,header;
    UUID userId,companyId;
    @BeforeEach void setup() {
        String key=UUID.randomUUID().toString();
        var user=users.saveAndFlush(new User(key+"@example.test",encoder.encode("test-password-123"),"Test"));
        var company=companies.saveAndFlush(new Company(key.substring(0,13),"Own",null));
        var other=companies.saveAndFlush(new Company(key.substring(14,27),"Other",null));
        userId=user.getId(); companyId=company.getId();
        members.saveAndFlush(new UserCompanyAssignment(userId,companyId));
        members.saveAndFlush(new UserCompanyAssignment(userId,other.getId()));
        grants.assignAdministrator(userId,companyId);
        grants.assignAdministrator(userId,other.getId());
        base="/api/v1/companies/"+companyId+"/customers";
        otherBase="/api/v1/companies/"+other.getId()+"/customers";
        header="Bearer "+tokens.login(user.getEmail(),"test-password-123").accessToken();
    }
    Map<String,Object> request(String name,long version) {
        return Map.of("personType","NATURAL","identificationType","RUC","identification","1799999999001",
            "legalName",name,"email","customer@example.test","phone","0999999999","address","Quito",
            "status","ACTIVE","version",version);
    }
    String create(String path) throws Exception {
        var response=mvc.perform(post(path).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(request("Customer",0)))).andExpect(status().isCreated()).andReturn();
        return json.readTree(response.getResponse().getContentAsString()).get("id").asText();
    }
    @Test void createReadUpdateAndDeactivate() throws Exception {
        String id=create(base);
        mvc.perform(get(base+"/"+id).header("Authorization",header)).andExpect(status().isOk())
            .andExpect(jsonPath("$.legalName").value("Customer"));
        var update=new java.util.HashMap<>(request("Updated",0)); update.put("status","INACTIVE");
        mvc.perform(put(base+"/"+id).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(update))).andExpect(status().isOk())
            .andExpect(jsonPath("$.version").value(1)).andExpect(jsonPath("$.status").value("INACTIVE"));
        mvc.perform(get(base+"?status=ACTIVE").header("Authorization",header)).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
    }
    @Test void resourceCannotBeMovedOrReadThroughAnotherCompany() throws Exception {
        String id=create(base);
        mvc.perform(get(otherBase+"/"+id).header("Authorization",header)).andExpect(status().isNotFound());
        mvc.perform(put(otherBase+"/"+id).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(request("Attempt",0)))).andExpect(status().isNotFound());
        mvc.perform(get(otherBase).header("Authorization",header)).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
    }
    @Test void identifierUniquenessIsScopedToCompany() throws Exception {
        create(base);
        mvc.perform(post(base).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(request("Duplicate",0)))).andExpect(status().isConflict());
        create(otherBase);
    }
    @Test void staleUpdateDoesNotOverwriteData() throws Exception {
        String id=create(base);
        mvc.perform(put(base+"/"+id).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(request("First",0)))).andExpect(status().isOk());
        mvc.perform(put(base+"/"+id).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(request("Stale",0)))).andExpect(status().isConflict());
        mvc.perform(get(base+"/"+id).header("Authorization",header)).andExpect(jsonPath("$.legalName").value("First"));
    }
    @Test void filtersPaginationAndSortAreValidated() throws Exception {
        create(base);
        mvc.perform(get(base+"?q=customer&size=1&sort=identification").header("Authorization",header))
            .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get(base+"?q=unmatched").header("Authorization",header)).andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(base+"?sort=passwordHash").header("Authorization",header)).andExpect(status().isBadRequest());
        mvc.perform(get(base+"?size=101").header("Authorization",header)).andExpect(status().isBadRequest());
    }
    @Test void invalidIdentificationIsRejected() throws Exception {
        var invalid=new java.util.HashMap<>(request("Customer",0)); invalid.put("identification","123");
        mvc.perform(post(base).header("Authorization",header).contentType("application/json")
            .content(json.writeValueAsString(invalid))).andExpect(status().isBadRequest());
    }
    @Test void companyReaderDoesNotGainCustomerPermission() throws Exception {
        var role=UUID.randomUUID();
        // Real PostgreSQL fixture with only company:read, never a mock authorization.
        var jdbc=new org.springframework.jdbc.core.JdbcTemplate(
            new org.springframework.jdbc.datasource.DriverManagerDataSource(POSTGRES.getJdbcUrl(),POSTGRES.getUsername(),POSTGRES.getPassword()));
        jdbc.update("INSERT INTO app.roles(id,code,name) VALUES (?,?,?)",role,role.toString(),"Reader");
        jdbc.update("INSERT INTO app.role_permissions(role_id,permission_id) SELECT ?,id FROM app.permissions WHERE code='company:read'",role);
        jdbc.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",userId,companyId);
        grants.assignRole(userId,companyId,role);
        mvc.perform(get(base).header("Authorization",header)).andExpect(status().isForbidden());
    }
}
