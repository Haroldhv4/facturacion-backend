package ec.com.prograwebs.facturacion.security.application;

import ec.com.prograwebs.facturacion.security.domain.User;
import ec.com.prograwebs.facturacion.security.infrastructure.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BootstrapService {
    private final UserRepository users;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    public BootstrapService(UserRepository users, JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.users=users; this.jdbc=jdbc; this.encoder=encoder;
    }
    @Transactional
    public void initialize(String email,String password,String name) {
        jdbc.execute("SELECT pg_advisory_xact_lock(782340125)");
        if (users.count()!=0) throw new IllegalStateException("Bootstrap requires an empty user table; disable bootstrap");
        if (email==null || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+") || email.length()>254
                || name==null || name.isBlank() || name.length()>200 || password==null
                || password.length()<12 || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalStateException("Invalid bootstrap configuration");
        users.saveAndFlush(new User(email,encoder.encode(password),name));
    }
}
