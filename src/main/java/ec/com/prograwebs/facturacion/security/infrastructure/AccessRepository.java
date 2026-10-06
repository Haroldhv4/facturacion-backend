package ec.com.prograwebs.facturacion.security.infrastructure;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccessRepository {
    private final JdbcTemplate jdbc;
    public AccessRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean isMember(UUID user, UUID company) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM app.user_companies uc
            JOIN app.users u ON u.id=uc.user_id JOIN app.companies c ON c.id=uc.company_id
            WHERE uc.user_id=? AND uc.company_id=? AND u.status='ACTIVE' AND c.status='ACTIVE')
            """, Boolean.class, user, company));
    }

    public boolean hasPermission(UUID user, UUID company, String permission) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM app.company_user_roles ur
            JOIN app.role_permissions rp ON rp.role_id=ur.role_id
            JOIN app.permissions p ON p.id=rp.permission_id
            WHERE ur.user_id=? AND ur.company_id=? AND p.code=?)
            """, Boolean.class, user, company, permission));
    }

    public void assignAdministrator(UUID user, UUID company) {
        jdbc.update("""
            INSERT INTO app.company_user_roles(user_id,company_id,role_id)
            SELECT ?,?,id FROM app.roles WHERE code='COMPANY_ADMIN'
            """, user, company);
    }

    public void audit(UUID actor, UUID company, String operation, UUID entity) {
        jdbc.update("INSERT INTO app.audit_events(id,actor_id,company_id,operation,entity_id) VALUES (?,?,?,?,?)",
            UUID.randomUUID(), actor, company, operation, entity);
    }

    public record CompanyContext(UUID id,String legalName,java.util.List<String> permissions) { }
    public java.util.List<CompanyContext> contexts(UUID user) {
        return jdbc.query("""
            SELECT c.id,c.legal_name FROM app.user_companies uc JOIN app.companies c ON c.id=uc.company_id
            WHERE uc.user_id=? AND c.status='ACTIVE' ORDER BY c.legal_name,c.id
            """, (rs,row) -> new CompanyContext(rs.getObject(1,UUID.class),rs.getString(2),
                permissions(user,rs.getObject(1,UUID.class))),user);
    }
    public java.util.List<String> permissions(UUID user,UUID company) {
        return jdbc.query("""
            SELECT DISTINCT p.code FROM app.company_user_roles ur
            JOIN app.role_permissions rp ON rp.role_id=ur.role_id
            JOIN app.permissions p ON p.id=rp.permission_id
            WHERE ur.user_id=? AND ur.company_id=? ORDER BY p.code
            """,(rs,row) -> rs.getString(1),user,company);
    }
    public java.util.Optional<UUID> role(String code) {
        return jdbc.query("SELECT id FROM app.roles WHERE code=?",(rs,row)->rs.getObject(1,UUID.class),code)
            .stream().findFirst();
    }
    public java.util.List<String> rolePermissions(UUID role) {
        return jdbc.query("SELECT p.code FROM app.role_permissions rp JOIN app.permissions p ON p.id=rp.permission_id WHERE rp.role_id=?",
            (rs,row)->rs.getString(1),role);
    }
    public void assignRole(UUID user,UUID company,UUID role) {
        jdbc.update("INSERT INTO app.company_user_roles(user_id,company_id,role_id) VALUES (?,?,?) ON CONFLICT DO NOTHING",user,company,role);
    }
}
