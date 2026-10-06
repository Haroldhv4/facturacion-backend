package ec.com.prograwebs.facturacion.security.infrastructure;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class LoginAttemptRepository {
    private final JdbcTemplate jdbc;
    public LoginAttemptRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    @Transactional(propagation=Propagation.REQUIRES_NEW)
    public int record(String identity) {
        return jdbc.queryForObject("""
            INSERT INTO app.login_attempts(identity_hash,attempts,expires_at)
            VALUES (?,1,CURRENT_TIMESTAMP+INTERVAL '15 minutes')
            ON CONFLICT(identity_hash) DO UPDATE SET
            attempts=CASE WHEN app.login_attempts.expires_at<=CURRENT_TIMESTAMP THEN 1 ELSE app.login_attempts.attempts+1 END,
            expires_at=CASE WHEN app.login_attempts.expires_at<=CURRENT_TIMESTAMP THEN CURRENT_TIMESTAMP+INTERVAL '15 minutes' ELSE app.login_attempts.expires_at END
            RETURNING attempts
            """,Integer.class,identity);
    }
    public void clear(String identity) { jdbc.update("DELETE FROM app.login_attempts WHERE identity_hash=?",identity); }
}
