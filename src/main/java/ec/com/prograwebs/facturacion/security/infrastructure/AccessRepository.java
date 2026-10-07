package ec.com.prograwebs.facturacion.security.infrastructure;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class AccessRepository {
    private final JdbcTemplate jdbc;
    private final tools.jackson.databind.ObjectMapper json;
    public AccessRepository(JdbcTemplate jdbc,tools.jackson.databind.ObjectMapper json) { this.jdbc = jdbc;this.json=json; }

    public boolean isMember(UUID user, UUID company) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM app.user_companies uc
            JOIN app.users u ON u.id=uc.user_id JOIN app.companies c ON c.id=uc.company_id
            WHERE uc.user_id=? AND uc.company_id=? AND u.status='ACTIVE' AND c.status='ACTIVE')
            """, Boolean.class, user, company));
    }
    public boolean isMemberIncludingInactiveCompany(UUID user,UUID company){return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM app.user_companies m JOIN app.users u ON u.id=m.user_id WHERE m.user_id=? AND m.company_id=? AND u.status='ACTIVE')",Boolean.class,user,company));}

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
    public void auditDetail(UUID actor,UUID company,UUID branch,String operation,UUID entity,Object details){jdbc.update("INSERT INTO app.audit_events(id,actor_id,company_id,branch_id,operation,entity_id,details) VALUES(?,?,?,?,?,?,?::jsonb)",UUID.randomUUID(),actor,company,branch,operation,entity,json.writeValueAsString(details));}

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

    public void lockCompany(UUID company) {
        jdbc.queryForObject("SELECT id FROM app.companies WHERE id=? FOR UPDATE",UUID.class,company);
    }
    public boolean isLastAdministrator(UUID user,UUID company) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
            SELECT EXISTS(SELECT 1 FROM app.company_user_roles ur JOIN app.roles r ON r.id=ur.role_id
            WHERE ur.user_id=? AND ur.company_id=? AND r.code='COMPANY_ADMIN')
            AND (SELECT count(*) FROM app.company_user_roles ur JOIN app.roles r ON r.id=ur.role_id
                 JOIN app.users u ON u.id=ur.user_id WHERE ur.company_id=? AND r.code='COMPANY_ADMIN' AND u.status='ACTIVE')<=1
            """,Boolean.class,user,company,company));
    }
    public void removeRole(UUID user,UUID company,UUID role) {
        jdbc.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=? AND role_id=?",user,company,role);
    }
    public boolean belongsToCompany(UUID branch,UUID company) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM app.branches WHERE id=? AND company_id=? AND status='ACTIVE')",
            Boolean.class,branch,company));
    }
    public void assignBranch(UUID user,UUID company,UUID branch) {
        jdbc.update("INSERT INTO app.user_branches(user_id,company_id,branch_id) VALUES (?,?,?) ON CONFLICT DO NOTHING",user,company,branch);
    }
    public record Member(UUID id,String email,String fullName,String status) { }
    public ec.com.prograwebs.facturacion.common.api.PageResponse<Member> members(UUID company,int page,int size) {
        var rows=jdbc.query("""
            SELECT u.id,u.email,u.full_name,u.status FROM app.user_companies uc JOIN app.users u ON u.id=uc.user_id
            WHERE uc.company_id=? ORDER BY u.email,u.id LIMIT ? OFFSET ?
            """,(rs,row)->new Member(rs.getObject(1,UUID.class),rs.getString(2),rs.getString(3),rs.getString(4)),company,size,page*size);
        long count=jdbc.queryForObject("SELECT count(*) FROM app.user_companies WHERE company_id=?",Long.class,company);
        return new ec.com.prograwebs.facturacion.common.api.PageResponse<>(rows,page,size,count);
    }
    public record AuditEvent(UUID id,UUID actorId,String operation,UUID entityId,java.time.OffsetDateTime occurredAt,UUID branchId,java.util.Map<String,Object> details) { }
    public ec.com.prograwebs.facturacion.common.api.PageResponse<AuditEvent> auditEvents(UUID company,UUID actor,int page,int size) {
        boolean all=hasPermission(actor,company,"branch:all");
        String scope=" company_id=? AND (branch_id IS NULL OR ? OR EXISTS(SELECT 1 FROM app.user_branches b WHERE b.user_id=? AND b.company_id=app.audit_events.company_id AND b.branch_id=app.audit_events.branch_id)) ";
        var rows=jdbc.query("""
            SELECT id,actor_id,operation,entity_id,occurred_at,branch_id,details FROM app.audit_events
            WHERE
            """+scope+" ORDER BY occurred_at DESC,id LIMIT ? OFFSET ?",(rs,row)->new AuditEvent(rs.getObject(1,UUID.class),rs.getObject(2,UUID.class),rs.getString(3),
                rs.getObject(4,UUID.class),rs.getObject(5,java.time.OffsetDateTime.class),rs.getObject(6,UUID.class),json.readValue(rs.getString(7),new tools.jackson.core.type.TypeReference<java.util.Map<String,Object>>(){})),company,all,actor,size,page*size);
        long count=jdbc.queryForObject("SELECT count(*) FROM app.audit_events WHERE "+scope,Long.class,company,all,actor);
        return new ec.com.prograwebs.facturacion.common.api.PageResponse<>(rows,page,size,count);
    }
}
