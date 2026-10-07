package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.company.domain.*;
import ec.com.prograwebs.facturacion.company.infrastructure.*;
import ec.com.prograwebs.facturacion.security.domain.*;
import ec.com.prograwebs.facturacion.security.infrastructure.*;
import ec.com.prograwebs.facturacion.security.application.TokenService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;
import java.util.*;

@SpringBootTest @AutoConfigureMockMvc
public abstract class ErpIntegrationSupport extends PostgresTestSupport {
    @Autowired protected MockMvc mvc; @Autowired protected ObjectMapper json;
    @Autowired protected JdbcTemplate db; @Autowired UserRepository users;
    @Autowired CompanyRepository companies; @Autowired BranchRepository branches;
    @Autowired UserCompanyRepository memberships; @Autowired protected AccessRepository grants;
    @Autowired PasswordEncoder passwords; @Autowired TokenService tokens;
    protected UUID company,foreign,branch,secondBranch,actor; protected String bearer;
    @BeforeEach void setupErp(){
        String key=UUID.randomUUID().toString();
        var user=users.saveAndFlush(new User(key+"@example.test",passwords.encode("only-testing-password"),"ERP test"));actor=user.getId();
        var c=companies.saveAndFlush(new Company(Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L,9_999_999_999L))+"001","ERP",null));company=c.getId();
        foreign=companies.saveAndFlush(new Company(Long.toString(java.util.concurrent.ThreadLocalRandom.current().nextLong(1_000_000_000L,9_999_999_999L))+"001","Other",null)).getId();
        memberships.saveAndFlush(new UserCompanyAssignment(actor,company));grants.assignAdministrator(actor,company);
        branch=branches.saveAndFlush(new Branch(c,"001","Main",null)).getId();
        secondBranch=branches.saveAndFlush(new Branch(c,"002","Other branch",null)).getId();
        bearer="Bearer "+tokens.login(user.getEmail(),"only-testing-password").accessToken();authenticate();
    }
    protected void authenticate(){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(actor,null,List.of()));}
    @AfterEach void clearErp(){SecurityContextHolder.clearContext();}
}


