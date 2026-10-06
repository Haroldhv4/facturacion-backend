package ec.com.prograwebs.facturacion.security.infrastructure;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class SessionRepository {
    private final JdbcTemplate jdbc;
    public SessionRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public record RefreshSession(UUID id, UUID user, boolean consumed, boolean revoked,
                                 OffsetDateTime expires, boolean active) { }

    public Optional<UUID> authenticate(String hash) {
        return jdbc.query("""
            SELECT s.user_id FROM app.auth_sessions s JOIN app.users u ON u.id=s.user_id
            WHERE s.access_hash=? AND NOT s.revoked AND s.access_expires_at>CURRENT_TIMESTAMP
            AND s.refresh_expires_at>CURRENT_TIMESTAMP AND u.status='ACTIVE'
            """, (rs, row) -> rs.getObject(1, UUID.class), hash).stream().findFirst();
    }

    public void create(UUID session, UUID user, String access, OffsetDateTime accessExpiry,
                       OffsetDateTime refreshExpiry) {
        jdbc.update("""
            INSERT INTO app.auth_sessions(id,user_id,access_hash,access_expires_at,refresh_expires_at)
            VALUES (?,?,?,?,?)
            """, session, user, access, accessExpiry, refreshExpiry);
    }
    public void addRefresh(UUID session, String hash) {
        jdbc.update("INSERT INTO app.refresh_tokens(token_hash,session_id) VALUES (?,?)", hash, session);
    }
    public Optional<RefreshSession> lockRefresh(String hash) {
        return jdbc.query("""
            SELECT s.id,s.user_id,r.consumed,s.revoked,s.refresh_expires_at,u.status
            FROM app.refresh_tokens r JOIN app.auth_sessions s ON s.id=r.session_id
            JOIN app.users u ON u.id=s.user_id WHERE r.token_hash=? FOR UPDATE OF s,r
            """, (rs, row) -> new RefreshSession(rs.getObject(1, UUID.class),rs.getObject(2, UUID.class),
                rs.getBoolean(3),rs.getBoolean(4),rs.getObject(5, OffsetDateTime.class),
                "ACTIVE".equals(rs.getString(6))), hash).stream().findFirst();
    }
    public void rotate(UUID session, String oldRefresh, String access, OffsetDateTime expiry) {
        jdbc.update("UPDATE app.refresh_tokens SET consumed=TRUE WHERE token_hash=?", oldRefresh);
        jdbc.update("UPDATE app.auth_sessions SET access_hash=?,access_expires_at=? WHERE id=?",
            access, expiry, session);
    }
    public void revoke(UUID session) {
        jdbc.update("UPDATE app.auth_sessions SET revoked=TRUE WHERE id=?", session);
    }
    public void logout(UUID user, String access) {
        jdbc.update("UPDATE app.auth_sessions SET revoked=TRUE WHERE user_id=? AND access_hash=?", user, access);
    }
}
