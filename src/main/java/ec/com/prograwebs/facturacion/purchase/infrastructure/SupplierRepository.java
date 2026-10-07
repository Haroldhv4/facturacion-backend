package ec.com.prograwebs.facturacion.purchase.infrastructure;
import static ec.com.prograwebs.facturacion.purchase.api.SupplierContracts.*;
import ec.com.prograwebs.facturacion.customer.domain.Customer.IdentificationType;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.springframework.jdbc.core.*;import org.springframework.stereotype.Repository;import java.util.*;
@Repository public class SupplierRepository {
 private final JdbcTemplate db;public SupplierRepository(JdbcTemplate db){this.db=db;}
 private final RowMapper<Supplier> mapper=(r,n)->new Supplier(r.getObject("id",UUID.class),IdentificationType.valueOf(r.getString("identification_type")),r.getString("identification"),r.getString("legal_name"),r.getString("email"),r.getString("phone"),r.getString("address"),r.getBoolean("active"),r.getLong("version"));
 public Supplier get(UUID c,UUID id){return db.query("SELECT * FROM app.suppliers WHERE company_id=? AND id=?",mapper,c,id).stream().findFirst().orElseThrow(()->new NotFoundException("Supplier not found"));}
 public List<Supplier> list(UUID c,int page,int size){return db.query("SELECT * FROM app.suppliers WHERE company_id=? ORDER BY legal_name,id LIMIT ? OFFSET ?",mapper,c,size,page*size);}
 public void save(UUID c,UUID id,Request r,boolean create){
  if(create)db.update("INSERT INTO app.suppliers(id,company_id,identification_type,identification,legal_name,email,phone,address,active) VALUES (?,?,?,?,?,?,?,?,?)",id,c,r.identificationType().name(),r.identification().trim(),r.legalName().trim(),r.email(),r.phone(),r.address(),r.active());
  else if(db.update("UPDATE app.suppliers SET identification_type=?,identification=?,legal_name=?,email=?,phone=?,address=?,active=?,version=version+1 WHERE id=? AND company_id=? AND version=?",r.identificationType().name(),r.identification().trim(),r.legalName().trim(),r.email(),r.phone(),r.address(),r.active(),id,c,r.version())!=1)throw new ConflictException("Supplier changed; reload");
 }
}
