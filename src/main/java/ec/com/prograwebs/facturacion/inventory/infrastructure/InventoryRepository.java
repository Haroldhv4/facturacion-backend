package ec.com.prograwebs.facturacion.inventory.infrastructure;
import static ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.math.BigDecimal;

@Repository
public class InventoryRepository {
    private final JdbcTemplate db;public InventoryRepository(JdbcTemplate db){this.db=db;}
    private final RowMapper<Warehouse> warehouseMapper=(r,n)->new Warehouse(r.getObject("id",UUID.class),r.getObject("branch_id",UUID.class),r.getString("code"),r.getString("name"),r.getBoolean("active"));
    private final RowMapper<Movement> movementMapper=(r,n)->new Movement(r.getObject("id",UUID.class),r.getObject("operation_id",UUID.class),r.getObject("warehouse_id",UUID.class),r.getObject("product_id",UUID.class),r.getBigDecimal("quantity"),r.getBigDecimal("balance"),r.getBigDecimal("unit_cost"),r.getString("reason"),r.getObject("occurred_at",java.time.OffsetDateTime.class));
    public Warehouse warehouse(UUID company,UUID id){return db.query("SELECT * FROM app.warehouses WHERE company_id=? AND id=?",warehouseMapper,company,id).stream().findFirst().orElseThrow(()->new NotFoundException("Warehouse not found"));}
    public void create(UUID company,UUID id,WarehouseRequest r){db.update("INSERT INTO app.warehouses(id,company_id,branch_id,code,name,active) VALUES (?,?,?,?,?,?)",id,company,r.branchId(),r.code(),r.name(),r.active());}
    public List<Warehouse> warehouses(UUID company,UUID branch,int page,int size){return db.query("SELECT * FROM app.warehouses WHERE company_id=? AND branch_id=? ORDER BY code,id LIMIT ? OFFSET ?",warehouseMapper,company,branch,size,page*size);}
    public Stock lockStock(UUID company,UUID warehouse,UUID product){
        db.update("INSERT INTO app.stock(company_id,warehouse_id,product_id) VALUES (?,?,?) ON CONFLICT DO NOTHING",company,warehouse,product);
        return db.queryForObject("SELECT product_id,quantity,average_cost FROM app.stock WHERE company_id=? AND warehouse_id=? AND product_id=? FOR UPDATE",
            (r,n)->new Stock(r.getObject(1,UUID.class),r.getBigDecimal(2),r.getBigDecimal(3)),company,warehouse,product);
    }
    public void balance(UUID company,UUID warehouse,UUID product,BigDecimal quantity,BigDecimal cost){db.update("UPDATE app.stock SET quantity=?,average_cost=? WHERE company_id=? AND warehouse_id=? AND product_id=?",quantity,cost,company,warehouse,product);}
    public UUID movement(UUID company,UUID warehouse,UUID product,UUID operation,BigDecimal delta,BigDecimal balance,BigDecimal cost,String reason,UUID actor){
        UUID id=UUID.randomUUID();db.update("INSERT INTO app.inventory_movements(id,company_id,warehouse_id,product_id,operation_id,quantity,balance,unit_cost,reason,actor_id) VALUES (?,?,?,?,?,?,?,?,?,?)",id,company,warehouse,product,operation,delta,balance,cost,reason,actor);return id;
    }
    public List<Stock> stocks(UUID company,UUID warehouse,int page,int size){return db.query("SELECT product_id,quantity,average_cost FROM app.stock WHERE company_id=? AND warehouse_id=? ORDER BY product_id LIMIT ? OFFSET ?",(r,n)->new Stock(r.getObject(1,UUID.class),r.getBigDecimal(2),r.getBigDecimal(3)),company,warehouse,size,page*size);}
    public List<Movement> movements(UUID company,UUID warehouse,UUID product,int page,int size){return db.query("SELECT * FROM app.inventory_movements WHERE company_id=? AND warehouse_id=? AND product_id=? ORDER BY ledger_sequence LIMIT ? OFFSET ?",movementMapper,company,warehouse,product,size,page*size);}
    public List<Movement> operation(UUID company,UUID operation){return db.query("SELECT * FROM app.inventory_movements WHERE company_id=? AND operation_id=? ORDER BY warehouse_id,id",movementMapper,company,operation);}
}
