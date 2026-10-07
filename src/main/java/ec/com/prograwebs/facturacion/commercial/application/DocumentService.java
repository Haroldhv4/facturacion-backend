package ec.com.prograwebs.facturacion.commercial.application;
import static ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.commercial.domain.Amounts;
import ec.com.prograwebs.facturacion.commercial.infrastructure.DocumentRepository;
import ec.com.prograwebs.facturacion.catalog.infrastructure.CatalogRepository;
import ec.com.prograwebs.facturacion.customer.infrastructure.CustomerRepository;
import ec.com.prograwebs.facturacion.customer.domain.Customer;
import ec.com.prograwebs.facturacion.purchase.infrastructure.SupplierRepository;
import ec.com.prograwebs.facturacion.inventory.application.InventoryService;
import ec.com.prograwebs.facturacion.security.application.BranchAccess;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;
import ec.com.prograwebs.facturacion.common.exception.*;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import java.util.*;import java.math.*;

@Service @Transactional public class DocumentService {
 private final DocumentRepository repo;private final CatalogRepository catalog;private final CustomerRepository customers;private final SupplierRepository suppliers;
 private final InventoryService inventory;private final BranchAccess access;private final OperationRepository operations;
 public DocumentService(DocumentRepository repo,CatalogRepository catalog,CustomerRepository customers,SupplierRepository suppliers,InventoryService inventory,BranchAccess access,OperationRepository operations){this.repo=repo;this.catalog=catalog;this.customers=customers;this.suppliers=suppliers;this.inventory=inventory;this.access=access;this.operations=operations;}
 private String permission(Kind kind,boolean write){return (kind==Kind.PURCHASE?"purchase:":"commercial:")+(write?"write":"read");}
 public Document create(UUID company,Create r){
  var w=inventory.authorize(company,r.warehouseId(),permission(r.kind(),true));UUID actor=access.require(company,w.branchId(),permission(r.kind(),true));
  UUID existing=operations.reserve(company,r.requestId(),"document.create",r);if(existing!=null)return repo.get(company,existing,false);
  Party party;
  if(r.kind()==Kind.PURCHASE){var p=suppliers.get(company,r.partyId());if(!p.active())throw new ConflictException("Inactive supplier");party=new Party(p.identificationType().name(),p.identification(),p.legalName(),p.email(),p.address());}
  else{var p=customers.findByIdAndCompanyId(r.partyId(),company).orElseThrow(()->new NotFoundException("Customer not found"));if(p.getStatus()!=Customer.Status.ACTIVE)throw new ConflictException("Inactive customer");party=new Party(p.getIdentificationType().name(),p.getIdentification(),p.getLegalName(),p.getEmail(),p.getAddress());}
  if(r.lines().isEmpty()||r.lines().size()>100)throw new IllegalArgumentException("1 to 100 lines required");
  var ids=new HashSet<UUID>();var lines=new ArrayList<Line>();
  for(LineRequest l:r.lines()){if(!ids.add(l.productId()))throw new IllegalArgumentException("Duplicate product line");var p=catalog.product(company,l.productId());if(!p.active())throw new ConflictException("Inactive product");
   lines.add(Amounts.line(p.id(),p.sku(),p.name(),p.kind().name(),l.quantity(),l.unitPrice(),l.discount(),p.taxes(),r.documentDate()));}
  UUID id=UUID.randomUUID();repo.create(company,w.branchId(),id,r,null,party,lines);operations.audit(actor,company,w.branchId(),"document.create",id,r);
  operations.complete(company,r.requestId(),id);return repo.get(company,id,false);
 }
 @Transactional(readOnly=true)public Document get(UUID company,UUID id){var d=repo.get(company,id,false);access.require(company,d.branchId(),permission(d.kind(),false));return d;}
 @Transactional(readOnly=true)public List<Document> list(UUID company,UUID branch,Kind kind,int page,int size){access.require(company,branch,permission(kind,false));PageResponse.validate(page,size);return repo.list(company,branch,kind,page,size);}
 public Document confirm(UUID company,UUID id,Action action){
  var d=repo.get(company,id,true);UUID actor=access.require(company,d.branchId(),permission(d.kind(),true));
  if(operations.reserve(company,action.requestId(),"document.confirm",List.of(id,action))!=null)return d;
  if(!d.status().equals("DRAFT"))throw new ConflictException("Document is not draft");
  if(d.kind()==Kind.SALE){for(Line l:d.lines())if(l.productKind().equals("PRODUCT"))inventory.post(company,d.warehouseId(),l.productId(),l.quantity().negate(),BigDecimal.ZERO,"Sale "+id,id,actor);}
  repo.status(company,id,"CONFIRMED");operations.audit(actor,company,d.branchId(),"document.confirm",id,Map.of("before",d.status(),"after","CONFIRMED"));operations.complete(company,action.requestId(),id);return repo.get(company,id,false);
 }
 public Document receive(UUID company,UUID id,Receive r){
  var d=repo.get(company,id,true);UUID actor=access.require(company,d.branchId(),"purchase:write");
  if(d.kind()!=Kind.PURCHASE)throw new ConflictException("Not a purchase");
  if(operations.reserve(company,r.requestId(),"purchase.receive",List.of(id,r))!=null)return d;
  if(!Set.of("CONFIRMED","PARTIALLY_RECEIVED").contains(d.status()))throw new ConflictException("Purchase cannot receive");
  var quantities=new HashMap<UUID,BigDecimal>();for(var l:r.lines()){if(l.quantity().signum()<=0||quantities.put(l.lineId(),l.quantity())!=null)throw new IllegalArgumentException("Invalid receipt lines");}
  if(quantities.isEmpty()||!d.lines().stream().map(Line::id).toList().containsAll(quantities.keySet()))throw new NotFoundException("Receipt line not found");
  for(Line l:d.lines())if(quantities.containsKey(l.id())){BigDecimal quantity=quantities.get(l.id());if(l.received().add(quantity).compareTo(l.quantity())>0)throw new ConflictException("Receipt exceeds ordered quantity");
   if(l.productKind().equals("PRODUCT"))inventory.post(company,d.warehouseId(),l.productId(),quantity,l.net().divide(l.quantity(),6,RoundingMode.HALF_UP),"Purchase "+id,r.requestId(),actor);}
  repo.receipt(company,id,r.requestId(),actor,r.lines());var updated=repo.get(company,id,false);
  repo.status(company,id,updated.lines().stream().allMatch(l->l.received().compareTo(l.quantity())==0)?"RECEIVED":"PARTIALLY_RECEIVED");
  operations.audit(actor,company,d.branchId(),"purchase.receive",id,r);operations.complete(company,r.requestId(),id);return repo.get(company,id,false);
 }
 public Document convert(UUID company,UUID id,Conversion r){
  var d=repo.get(company,id,true);UUID actor=access.require(company,d.branchId(),"commercial:write");
  UUID existing=operations.reserve(company,r.requestId(),"document.convert",List.of(id,r));if(existing!=null)return repo.get(company,existing,false);
  boolean allowed=(d.kind()==Kind.QUOTE&&(r.targetKind()==Kind.ORDER||r.targetKind()==Kind.SALE))||(d.kind()==Kind.ORDER&&r.targetKind()==Kind.SALE);
  if(!allowed||!d.status().equals("CONFIRMED"))throw new ConflictException("Invalid document conversion");
  var request=new Create(r.requestId(),d.warehouseId(),r.targetKind(),d.partyId(),d.documentDate(),List.of());
  var lines=d.lines().stream().map(l->new Line(UUID.randomUUID(),l.productId(),l.sku(),l.description(),l.productKind(),l.quantity(),l.unitPrice(),l.discount(),l.net(),l.tax(),l.total(),l.taxes(),BigDecimal.ZERO)).toList();
  UUID result=UUID.randomUUID();repo.create(company,d.branchId(),result,request,id,d.party(),lines);repo.status(company,id,"CONVERTED");
  operations.audit(actor,company,d.branchId(),"document.convert",id,Map.of("target",result,"kind",r.targetKind()));operations.complete(company,r.requestId(),result);return repo.get(company,result,false);
 }
 public Document cancel(UUID company,UUID id,Action r){
  var d=repo.get(company,id,true);UUID actor=access.require(company,d.branchId(),permission(d.kind(),true));
  if(operations.reserve(company,r.requestId(),"document.cancel",List.of(id,r))!=null)return d;
  if(!d.status().equals("DRAFT")&&!(d.status().equals("CONFIRMED")&&d.kind()!=Kind.SALE))throw new ConflictException("Posted documents require a compensating document");
  repo.status(company,id,"CANCELLED");operations.audit(actor,company,d.branchId(),"document.cancel",id,Map.of("before",d.status(),"after","CANCELLED"));operations.complete(company,r.requestId(),id);return repo.get(company,id,false);
 }
}
