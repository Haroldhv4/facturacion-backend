package ec.com.prograwebs.facturacion.security.infrastructure;
import org.springframework.stereotype.Repository;import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;import java.time.OffsetDateTime;
@Repository public class AccountRepository {
 private final JdbcTemplate db;public AccountRepository(JdbcTemplate db){this.db=db;}
 public record Session(UUID id,OffsetDateTime accessExpiresAt,OffsetDateTime refreshExpiresAt,boolean revoked){}
 public record Role(UUID id,String code,String name,List<String> permissions){}
 public String lockPassword(UUID user){return db.queryForObject("SELECT password_hash FROM app.users WHERE id=? AND status='ACTIVE' FOR UPDATE",String.class,user);}
 public void password(UUID user,String hash){db.update("UPDATE app.users SET password_hash=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",hash,user);revokeAll(user);}
 public List<Session> sessions(UUID user,int page,int size){return db.query("SELECT id,access_expires_at,refresh_expires_at,revoked FROM app.auth_sessions WHERE user_id=? ORDER BY refresh_expires_at DESC,id LIMIT ? OFFSET ?",(r,n)->new Session(r.getObject(1,UUID.class),r.getObject(2,OffsetDateTime.class),r.getObject(3,OffsetDateTime.class),r.getBoolean(4)),user,size,page*size);}
 public void revokeAll(UUID user){db.update("UPDATE app.auth_sessions SET revoked=TRUE WHERE user_id=?",user);}
 public int revoke(UUID user,UUID session){return db.update("UPDATE app.auth_sessions SET revoked=TRUE WHERE user_id=? AND id=?",user,session);}
 public List<Role> roles(){return db.query("SELECT id,code,name FROM app.roles ORDER BY code",(r,n)->new Role(r.getObject(1,UUID.class),r.getString(2),r.getString(3),db.queryForList("SELECT p.code FROM app.role_permissions rp JOIN app.permissions p ON p.id=rp.permission_id WHERE rp.role_id=? ORDER BY p.code",String.class,r.getObject(1,UUID.class))));}
 public int removeBranch(UUID user,UUID company,UUID branch){return db.update("DELETE FROM app.user_branches WHERE user_id=? AND company_id=? AND branch_id=?",user,company,branch);}
 public void removeMember(UUID user,UUID company){db.update("UPDATE app.company_invitations SET revoked=TRUE WHERE company_id=? AND email=(SELECT email FROM app.users WHERE id=?)",company,user);db.update("DELETE FROM app.user_branches WHERE user_id=? AND company_id=?",user,company);db.update("DELETE FROM app.company_user_roles WHERE user_id=? AND company_id=?",user,company);db.update("DELETE FROM app.user_companies WHERE user_id=? AND company_id=?",user,company);}
}
