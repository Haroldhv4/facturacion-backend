package ec.com.prograwebs.facturacion.security.infrastructure;
import org.springframework.stereotype.Repository;import org.springframework.jdbc.core.JdbcTemplate;
import java.util.*;import java.time.OffsetDateTime;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
@Repository public class InvitationRepository {
 private final JdbcTemplate db;public InvitationRepository(JdbcTemplate db){this.db=db;}
 public record Invitation(UUID id,UUID companyId,String companyName,OffsetDateTime expiresAt){}
 public String email(UUID user){return db.queryForObject("SELECT email FROM app.users WHERE id=? AND status='ACTIVE'",String.class,user);}
 public UUID create(UUID company,UUID actor,String email){UUID id=UUID.randomUUID();db.update("INSERT INTO app.company_invitations(id,company_id,email,invited_by,expires_at) VALUES(?,?,?,?,CURRENT_TIMESTAMP+interval '7 days')",id,company,email,actor);return id;}
 public List<Invitation> list(UUID user,int page,int size){return db.query("SELECT i.id,i.company_id,c.legal_name,i.expires_at FROM app.company_invitations i JOIN app.companies c ON c.id=i.company_id WHERE i.email=? AND NOT i.revoked AND i.accepted_at IS NULL AND i.expires_at>CURRENT_TIMESTAMP AND c.status='ACTIVE' ORDER BY i.created_at,i.id LIMIT ? OFFSET ?",(r,n)->new Invitation(r.getObject(1,UUID.class),r.getObject(2,UUID.class),r.getString(3),r.getObject(4,OffsetDateTime.class)),email(user),size,page*size);}
 public UUID accept(UUID user,UUID id){
  var companies=db.queryForList("SELECT i.company_id FROM app.company_invitations i JOIN app.companies c ON c.id=i.company_id WHERE i.id=? AND i.email=? AND NOT i.revoked AND i.expires_at>CURRENT_TIMESTAMP AND c.status='ACTIVE'",UUID.class,id,email(user));
  UUID company=companies.stream().findFirst().orElseThrow(()->new NotFoundException("Invitation not found"));
  // Same lock order as membership removal: company before invitation before membership.
  db.queryForObject("SELECT id FROM app.companies WHERE id=? AND status='ACTIVE' FOR UPDATE",UUID.class,company);
  var accepted=db.query("SELECT accepted_at FROM app.company_invitations WHERE id=? AND email=? AND NOT revoked AND expires_at>CURRENT_TIMESTAMP FOR UPDATE",(r,n)->r.getObject(1,OffsetDateTime.class),id,email(user));
  if(accepted.isEmpty())throw new NotFoundException("Invitation not found");
  if(accepted.getFirst()!=null){if(!Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM app.user_companies WHERE user_id=? AND company_id=?)",Boolean.class,user,company)))throw new NotFoundException("Invitation already consumed");return company;}
  db.update("INSERT INTO app.user_companies(user_id,company_id) VALUES(?,?) ON CONFLICT DO NOTHING",user,company);db.update("UPDATE app.company_invitations SET accepted_at=CURRENT_TIMESTAMP WHERE id=?",id);return company;
 }
 public void revoke(UUID company,UUID id){if(db.update("UPDATE app.company_invitations SET revoked=TRUE WHERE company_id=? AND id=?",company,id)!=1)throw new NotFoundException("Invitation not found");}
}
