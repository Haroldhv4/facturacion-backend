package ec.com.prograwebs.facturacion.catalog.infrastructure;

import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class CatalogRepository {
    private final JdbcTemplate db;
    public CatalogRepository(JdbcTemplate db) { this.db=db; }
    private final RowMapper<Tax> taxMapper=(r,n)->new Tax(r.getObject("id",UUID.class),r.getString("code"),r.getString("name"),
        r.getString("sri_tax_code"),r.getString("sri_percentage_code"),r.getBigDecimal("rate"),r.getObject("valid_from",java.time.LocalDate.class),r.getObject("valid_to",java.time.LocalDate.class));
    public Lookup lookup(UUID company,LookupKind kind,UUID id) {
        return db.query("SELECT id,code,name,active FROM app."+kind.name()+" WHERE company_id=? AND id=?",
            (r,n)->new Lookup(r.getObject(1,UUID.class),r.getString(2),r.getString(3),r.getBoolean(4)),company,id)
            .stream().findFirst().orElseThrow(()->new NotFoundException("Catalog value not found"));
    }
    public List<Lookup> lookups(UUID company,LookupKind kind,int page,int size) {
        return db.query("SELECT id,code,name,active FROM app."+kind.name()+" WHERE company_id=? ORDER BY code,id LIMIT ? OFFSET ?",
            (r,n)->new Lookup(r.getObject(1,UUID.class),r.getString(2),r.getString(3),r.getBoolean(4)),company,size,page*size);
    }
    public void saveLookup(UUID company,UUID id,LookupKind kind,LookupRequest r,boolean create) {
        if(create) db.update("INSERT INTO app."+kind.name()+"(id,company_id,code,name,active) VALUES (?,?,?,?,?)",id,company,r.code(),r.name().trim(),r.active());
        else db.update("UPDATE app."+kind.name()+" SET name=?,active=? WHERE id=? AND company_id=?",r.name().trim(),r.active(),id,company);
    }
    public Tax tax(UUID company,UUID id) {
        return db.query("SELECT * FROM app.tax_rates WHERE company_id=? AND id=?",taxMapper,company,id).stream().findFirst()
            .orElseThrow(()->new NotFoundException("Tax rate not found"));
    }
    public List<Tax> taxes(UUID company,int page,int size) {
        return db.query("SELECT * FROM app.tax_rates WHERE company_id=? ORDER BY code,valid_from,id LIMIT ? OFFSET ?",taxMapper,company,size,page*size);
    }
    public boolean overlap(UUID company,TaxRequest r) {
        return Boolean.TRUE.equals(db.queryForObject("SELECT EXISTS(SELECT 1 FROM app.tax_rates WHERE company_id=? AND code=? AND daterange(valid_from,valid_to,'[]') && daterange(?::date,?::date,'[]'))",
            Boolean.class,company,r.code(),r.validFrom(),r.validTo()));
    }
    public void createTax(UUID company,UUID id,TaxRequest r) {
        db.update("INSERT INTO app.tax_rates(id,company_id,code,name,sri_tax_code,sri_percentage_code,rate,valid_from,valid_to) VALUES (?,?,?,?,?,?,?,?,?)",
            id,company,r.code(),r.name(),r.sriTaxCode(),r.sriPercentageCode(),r.rate(),r.validFrom(),r.validTo());
    }
    public Product product(UUID company,UUID id) {
        return db.query("SELECT * FROM app.products WHERE company_id=? AND id=?",(r,n)->new Product(r.getObject("id",UUID.class),company,
            r.getString("sku"),r.getString("name"),ProductKind.valueOf(r.getString("kind")),r.getObject("category_id",UUID.class),r.getObject("unit_id",UUID.class),
            r.getBigDecimal("price"),r.getBoolean("active"),r.getLong("version"),productTaxes(company,id)),company,id).stream().findFirst()
            .orElseThrow(()->new NotFoundException("Product not found"));
    }
    public List<Tax> productTaxes(UUID company,UUID id) {
        return db.query("SELECT t.* FROM app.tax_rates t JOIN app.product_taxes pt ON pt.tax_rate_id=t.id AND pt.company_id=t.company_id WHERE pt.product_id=? AND pt.company_id=? ORDER BY t.code,t.id",taxMapper,id,company);
    }
    public PageResponse<Product> products(UUID company,int page,int size,String q) {
        String pattern="%"+q.toLowerCase(Locale.ROOT).replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%";
        var ids=db.query("SELECT id FROM app.products WHERE company_id=? AND lower(name) LIKE ? ESCAPE '\\' ORDER BY name,id LIMIT ? OFFSET ?",
            (r,n)->r.getObject(1,UUID.class),company,pattern,size,page*size);
        long count=db.queryForObject("SELECT count(*) FROM app.products WHERE company_id=? AND lower(name) LIKE ? ESCAPE '\\'",Long.class,company,pattern);
        return new PageResponse<>(ids.stream().map(id->product(company,id)).toList(),page,size,count);
    }
    public boolean saveProduct(UUID company,UUID id,ProductRequest r,boolean create) {
        if(create) db.update("INSERT INTO app.products(id,company_id,sku,name,kind,category_id,unit_id,price,active) VALUES (?,?,?,?,?,?,?,?,?)",
            id,company,r.sku().trim(),r.name().trim(),r.kind().name(),r.categoryId(),r.unitId(),r.price(),r.active());
        else if(db.update("UPDATE app.products SET sku=?,name=?,category_id=?,unit_id=?,price=?,active=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND company_id=? AND version=?",
            r.sku().trim(),r.name().trim(),r.categoryId(),r.unitId(),r.price(),r.active(),id,company,r.version())!=1) return false;
        db.update("DELETE FROM app.product_taxes WHERE product_id=? AND company_id=?",id,company);
        r.taxRateIds().forEach(t->db.update("INSERT INTO app.product_taxes(product_id,company_id,tax_rate_id) VALUES (?,?,?)",id,company,t));
        return true;
    }
    public void price(UUID company,UUID id,UUID actor,java.math.BigDecimal price) {
        db.update("INSERT INTO app.product_price_history(id,company_id,product_id,actor_id,price) VALUES (?,?,?,?,?)",UUID.randomUUID(),company,id,actor,price);
    }
    public List<Price> prices(UUID company,UUID product,int page,int size) {
        return db.query("SELECT id,price,actor_id,occurred_at FROM app.product_price_history WHERE company_id=? AND product_id=? ORDER BY occurred_at DESC,id LIMIT ? OFFSET ?",
            (r,n)->new Price(r.getObject(1,UUID.class),r.getBigDecimal(2),r.getObject(3,UUID.class),r.getObject(4,java.time.OffsetDateTime.class)),company,product,size,page*size);
    }
}
