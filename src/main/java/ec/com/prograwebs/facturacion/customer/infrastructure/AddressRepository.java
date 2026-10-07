package ec.com.prograwebs.facturacion.customer.infrastructure;
import static ec.com.prograwebs.facturacion.customer.api.AddressContracts.*;
import org.springframework.stereotype.Repository;import org.springframework.jdbc.core.*;import java.util.*;
import ec.com.prograwebs.facturacion.common.exception.*;
@Repository public class AddressRepository {
 private final JdbcTemplate db;public AddressRepository(JdbcTemplate db){this.db=db;}
 private final RowMapper<Address> mapper=(r,n)->new Address(r.getObject("id",UUID.class),r.getObject("customer_id",UUID.class),r.getString("label"),r.getString("address"),r.getString("city"),r.getString("province"),r.getString("country_code"),r.getString("postal_code"),r.getBoolean("active"),r.getLong("version"));
 public Address get(UUID company,UUID customer,UUID id){return db.query("SELECT * FROM app.customer_addresses WHERE company_id=? AND customer_id=? AND id=?",mapper,company,customer,id).stream().findFirst().orElseThrow(()->new NotFoundException("Address not found"));}
 public List<Address> list(UUID company,UUID customer,int page,int size){return db.query("SELECT * FROM app.customer_addresses WHERE company_id=? AND customer_id=? ORDER BY label,id LIMIT ? OFFSET ?",mapper,company,customer,size,page*size);}
 public void create(UUID company,UUID customer,UUID id,Request r){db.update("INSERT INTO app.customer_addresses(id,company_id,customer_id,label,address,city,province,country_code,postal_code,active) VALUES(?,?,?,?,?,?,?,?,?,?)",id,company,customer,r.label(),r.address(),r.city(),r.province(),r.countryCode(),r.postalCode(),r.active());}
 public void update(UUID company,UUID customer,UUID id,Request r){if(db.update("UPDATE app.customer_addresses SET label=?,address=?,city=?,province=?,country_code=?,postal_code=?,active=?,version=version+1 WHERE company_id=? AND customer_id=? AND id=? AND version=?",r.label(),r.address(),r.city(),r.province(),r.countryCode(),r.postalCode(),r.active(),company,customer,id,r.version())!=1)throw new ConflictException("Address version changed");}
}
