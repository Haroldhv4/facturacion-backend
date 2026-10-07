package ec.com.prograwebs.facturacion.common.infrastructure;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.security.application.TokenService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;
import java.util.UUID;

@Repository
public class OperationRepository {
    private final JdbcTemplate db; private final ObjectMapper json;
    public OperationRepository(JdbcTemplate db,ObjectMapper json){this.db=db;this.json=json;}
    // Must participate in the caller transaction: reservation, effects and completion commit together.
    public UUID reserve(UUID company,UUID request,String operation,Object payload){
        String hash=TokenService.hash(json.writeValueAsString(payload));
        db.update("INSERT INTO app.operation_keys(company_id,request_id,operation,request_hash) VALUES (?,?,?,?) ON CONFLICT DO NOTHING",company,request,operation,hash);
        return db.queryForObject("SELECT operation,request_hash,result_id FROM app.operation_keys WHERE company_id=? AND request_id=? FOR UPDATE",(r,n)->{
            if(!operation.equals(r.getString(1))||!hash.equals(r.getString(2)))throw new ConflictException("Idempotency key reused with different request");
            return r.getObject(3,UUID.class);
        },company,request);
    }
    public void complete(UUID company,UUID request,UUID result){db.update("UPDATE app.operation_keys SET result_id=? WHERE company_id=? AND request_id=?",result,company,request);}
    public void audit(UUID actor,UUID company,UUID branch,String operation,UUID entity,Object details){
        db.update("INSERT INTO app.audit_events(id,actor_id,company_id,branch_id,operation,entity_id,details) VALUES (?,?,?,?,?,?,?::jsonb)",
            UUID.randomUUID(),actor,company,branch,operation,entity,json.writeValueAsString(details));
    }
}
