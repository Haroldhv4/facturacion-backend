package ec.com.prograwebs.facturacion.commercial.infrastructure;
import static ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.springframework.jdbc.core.*;import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;import tools.jackson.core.type.TypeReference;
import java.util.*;import java.math.*;
@Repository public class DocumentRepository {
 private final JdbcTemplate db;private final ObjectMapper json;public DocumentRepository(JdbcTemplate db,ObjectMapper json){this.db=db;this.json=json;}
 public Document get(UUID company,UUID id,boolean lock){
  return db.query("SELECT * FROM app.business_documents WHERE company_id=? AND id=?"+(lock?" FOR UPDATE":""),(r,n)->{
   Kind kind=Kind.valueOf(r.getString("kind"));BigDecimal total=r.getBigDecimal("total"),paid=r.getBigDecimal("paid");
   return new Document(id,company,r.getObject("branch_id",UUID.class),r.getObject("warehouse_id",UUID.class),kind,r.getString("status"),
    r.getObject(kind==Kind.PURCHASE?"supplier_id":"customer_id",UUID.class),r.getObject("source_id",UUID.class),r.getObject("document_date",java.time.LocalDate.class),
    r.getBigDecimal("net"),r.getBigDecimal("tax"),total,paid,total.subtract(paid),r.getLong("version"),json.readValue(r.getString("party_snapshot"),Party.class),lines(company,id));
  },company,id).stream().findFirst().orElseThrow(()->new NotFoundException("Document not found"));
 }
 public List<Line> lines(UUID company,UUID id){return db.query("SELECT * FROM app.document_lines WHERE company_id=? AND document_id=? ORDER BY product_id",
  (r,n)->new Line(r.getObject("id",UUID.class),r.getObject("product_id",UUID.class),r.getString("sku"),r.getString("description"),r.getString("product_kind"),
   r.getBigDecimal("quantity"),r.getBigDecimal("unit_price"),r.getBigDecimal("discount"),r.getBigDecimal("net"),r.getBigDecimal("tax"),r.getBigDecimal("total"),
   json.readValue(r.getString("taxes"),new TypeReference<List<TaxAmount>>(){}),r.getBigDecimal("received")),company,id);}
 public void create(UUID company,UUID branch,UUID id,Create r,UUID source,Party party,List<Line> lines){
  BigDecimal net=lines.stream().map(Line::net).reduce(BigDecimal.ZERO,BigDecimal::add),tax=lines.stream().map(Line::tax).reduce(BigDecimal.ZERO,BigDecimal::add);
  db.update("INSERT INTO app.business_documents(id,company_id,branch_id,warehouse_id,kind,status,customer_id,supplier_id,source_id,document_date,net,tax,total,party_snapshot) VALUES (?,?,?,?,?,'DRAFT',?,?,?,?,?,?,?,?::jsonb)",
   id,company,branch,r.warehouseId(),r.kind().name(),r.kind()==Kind.PURCHASE?null:r.partyId(),r.kind()==Kind.PURCHASE?r.partyId():null,source,r.documentDate(),net,tax,net.add(tax),json.writeValueAsString(party));
  for(Line l:lines)db.update("INSERT INTO app.document_lines(id,company_id,document_id,product_id,sku,description,product_kind,quantity,unit_price,discount,net,tax,total,taxes) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?::jsonb)",
   l.id(),company,id,l.productId(),l.sku(),l.description(),l.productKind(),l.quantity(),l.unitPrice(),l.discount(),l.net(),l.tax(),l.total(),json.writeValueAsString(l.taxes()));
 }
 public List<Document> list(UUID company,UUID branch,Kind kind,int page,int size){return db.query("SELECT id FROM app.business_documents WHERE company_id=? AND branch_id=? AND kind=? ORDER BY document_date DESC,id LIMIT ? OFFSET ?",(r,n)->r.getObject(1,UUID.class),company,branch,kind.name(),size,page*size).stream().map(id->get(company,id,false)).toList();}
 public void status(UUID company,UUID id,String status){db.update("UPDATE app.business_documents SET status=?,version=version+1 WHERE company_id=? AND id=?",status,company,id);}
 public void receipt(UUID company,UUID document,UUID id,UUID actor,List<ReceiptLine> lines){
  db.update("INSERT INTO app.purchase_receipts(id,company_id,document_id,actor_id) VALUES (?,?,?,?)",id,company,document,actor);
  for(ReceiptLine l:lines){if(db.update("UPDATE app.document_lines SET received=received+? WHERE company_id=? AND document_id=? AND id=? AND received+?<=quantity",l.quantity(),company,document,l.lineId(),l.quantity())!=1)throw new ConflictException("Receipt exceeds pending quantity");
   db.update("INSERT INTO app.purchase_receipt_lines(receipt_id,company_id,line_id,quantity) VALUES (?,?,?,?)",id,company,l.lineId(),l.quantity());}
 }
}
