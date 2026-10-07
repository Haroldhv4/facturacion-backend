package ec.com.prograwebs.facturacion.payment.infrastructure;
import static ec.com.prograwebs.facturacion.payment.api.PaymentContracts.*;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.springframework.jdbc.core.*;import org.springframework.stereotype.Repository;import java.util.*;import java.math.*;
@Repository public class PaymentRepository {
 private final JdbcTemplate db;public PaymentRepository(JdbcTemplate db){this.db=db;}
 private final RowMapper<Method> methodMapper=(r,n)->new Method(r.getObject("id",UUID.class),r.getString("code"),r.getString("name"),r.getString("sri_code"),r.getBoolean("active"));
 private final RowMapper<Payment> paymentMapper=(r,n)->new Payment(r.getObject("id",UUID.class),r.getObject("document_id",UUID.class),r.getObject("method_id",UUID.class),r.getBigDecimal("amount"),r.getString("reference"),r.getString("status"),r.getObject("occurred_at",java.time.OffsetDateTime.class));
 public Method method(UUID company,UUID id){return db.query("SELECT * FROM app.payment_methods WHERE company_id=? AND id=?",methodMapper,company,id).stream().findFirst().orElseThrow(()->new NotFoundException("Payment method not found"));}
 public List<Method> methods(UUID company,int page,int size){return db.query("SELECT * FROM app.payment_methods WHERE company_id=? ORDER BY code,id LIMIT ? OFFSET ?",methodMapper,company,size,page*size);}
 public void saveMethod(UUID company,UUID id,MethodRequest r){db.update("INSERT INTO app.payment_methods(id,company_id,code,name,sri_code,active) VALUES (?,?,?,?,?,?)",id,company,r.code(),r.name(),r.sriCode(),r.active());}
 public Payment payment(UUID company,UUID id){return db.query("SELECT * FROM app.payments WHERE company_id=? AND id=?",paymentMapper,company,id).stream().findFirst().orElseThrow(()->new NotFoundException("Payment not found"));}
 public List<Payment> payments(UUID company,UUID document,int page,int size){return db.query("SELECT * FROM app.payments WHERE company_id=? AND document_id=? ORDER BY occurred_at,id LIMIT ? OFFSET ?",paymentMapper,company,document,size,page*size);}
 public void post(UUID company,UUID document,UUID id,UUID actor,Pay r){
  if(db.update("UPDATE app.business_documents SET paid=paid+?,version=version+1 WHERE company_id=? AND id=? AND paid+?<=total",r.amount(),company,document,r.amount())!=1)throw new ConflictException("Payment exceeds balance");
  db.update("INSERT INTO app.payments(id,company_id,document_id,method_id,amount,reference,status,actor_id) VALUES (?,?,?,?,?,?,'POSTED',?)",id,company,document,r.methodId(),r.amount(),r.reference(),actor);
 }
 public void voidPayment(UUID company,Payment p){
  if(db.update("UPDATE app.payments SET status='VOID' WHERE company_id=? AND id=? AND status='POSTED'",company,p.id())!=1)throw new ConflictException("Payment already void");
  db.update("UPDATE app.business_documents SET paid=paid-?,version=version+1 WHERE company_id=? AND id=?",p.amount(),company,p.documentId());
 }
}
