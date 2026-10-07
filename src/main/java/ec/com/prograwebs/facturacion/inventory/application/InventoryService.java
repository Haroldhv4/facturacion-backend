package ec.com.prograwebs.facturacion.inventory.application;
import static ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.inventory.infrastructure.InventoryRepository;
import ec.com.prograwebs.facturacion.catalog.infrastructure.CatalogRepository;
import ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.ProductKind;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;
import ec.com.prograwebs.facturacion.security.application.BranchAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.util.*;

@Service @Transactional
public class InventoryService {
    private final InventoryRepository repo;private final CatalogRepository catalog;private final BranchAccess access;private final OperationRepository operations;
    public InventoryService(InventoryRepository repo,CatalogRepository catalog,BranchAccess access,OperationRepository operations){this.repo=repo;this.catalog=catalog;this.access=access;this.operations=operations;}
    public Warehouse create(UUID company,WarehouseRequest r){UUID actor=access.require(company,r.branchId(),"inventory:write");UUID id=UUID.randomUUID();repo.create(company,id,r);operations.audit(actor,company,r.branchId(),"warehouse.create",id,r);return repo.warehouse(company,id);}
    public Warehouse authorize(UUID company,UUID warehouse,String permission){var w=repo.warehouse(company,warehouse);access.require(company,w.branchId(),permission);return w;}
    @Transactional(readOnly=true)public List<Warehouse> warehouses(UUID company,UUID branch,int page,int size){access.require(company,branch,"inventory:read");PageResponse.validate(page,size);return repo.warehouses(company,branch,page,size);}
    @Transactional(readOnly=true)public List<Stock> stocks(UUID company,UUID warehouse,int page,int size){authorize(company,warehouse,"inventory:read");PageResponse.validate(page,size);return repo.stocks(company,warehouse,page,size);}
    @Transactional(readOnly=true)public List<Movement> kardex(UUID company,UUID warehouse,UUID product,int page,int size){authorize(company,warehouse,"inventory:read");catalog.product(company,product);PageResponse.validate(page,size);return repo.movements(company,warehouse,product,page,size);}
    public List<Movement> adjust(UUID company,UUID warehouse,Adjustment r){
        var w=authorize(company,warehouse,"inventory:write");if(r.delta().signum()==0)throw new IllegalArgumentException("Zero movement");
        UUID existing=operations.reserve(company,r.requestId(),"inventory.adjust",List.of(warehouse,r));
        if(existing!=null)return repo.operation(company,existing);
        UUID actor=access.require(company,w.branchId(),"inventory:write");
        post(company,warehouse,r.productId(),r.delta(),r.unitCost(),r.reason(),r.requestId(),actor);
        operations.complete(company,r.requestId(),r.requestId());return repo.operation(company,r.requestId());
    }
    public List<Movement> transfer(UUID company,Transfer r){
        if(r.quantity().signum()<=0)throw new IllegalArgumentException("Positive quantity required");
        var source=authorize(company,r.sourceWarehouseId(),"inventory:write");authorize(company,r.targetWarehouseId(),"inventory:write");
        if(r.sourceWarehouseId().equals(r.targetWarehouseId()))throw new IllegalArgumentException("Different warehouses required");
        if(operations.reserve(company,r.requestId(),"inventory.transfer",r)!=null)return repo.operation(company,r.requestId());
        var sorted=new ArrayList<>(List.of(r.sourceWarehouseId(),r.targetWarehouseId()));sorted.sort(Comparator.naturalOrder());
        for(UUID w:sorted)repo.lockStock(company,w,r.productId());
        BigDecimal cost=repo.lockStock(company,r.sourceWarehouseId(),r.productId()).averageCost();
        UUID actor=access.require(company,source.branchId(),"inventory:write");
        post(company,r.sourceWarehouseId(),r.productId(),r.quantity().negate(),cost,r.reason(),r.requestId(),actor);
        post(company,r.targetWarehouseId(),r.productId(),r.quantity(),cost,r.reason(),r.requestId(),actor);
        operations.complete(company,r.requestId(),r.requestId());return repo.operation(company,r.requestId());
    }
    // Internal case-use port; callers must authorize their document permission and branch first.
    public void post(UUID company,UUID warehouse,UUID product,BigDecimal delta,BigDecimal cost,String reason,UUID operation,UUID actor){
        var w=repo.warehouse(company,warehouse);var p=catalog.product(company,product);
        if(!access.require(company,w.branchId(),"inventory:write").equals(actor))throw new org.springframework.security.access.AccessDeniedException("Actor mismatch");
        if(!w.active()||!p.active()||p.kind()!=ProductKind.PRODUCT)throw new ConflictException("Inactive warehouse/product or service cannot hold stock");
        if(delta.signum()==0||cost.signum()<0)throw new IllegalArgumentException("Invalid movement");
        var before=repo.lockStock(company,warehouse,product);BigDecimal balance=before.quantity().add(delta);
        if(balance.signum()<0)throw new ConflictException("Insufficient stock");
        BigDecimal movementCost=delta.signum()>0?cost:before.averageCost();
        BigDecimal average=delta.signum()>0?before.quantity().multiply(before.averageCost()).add(delta.multiply(cost)).divide(balance,6,RoundingMode.HALF_UP):before.averageCost();
        repo.balance(company,warehouse,product,balance,average);
        UUID movement=repo.movement(company,warehouse,product,operation,delta,balance,movementCost,reason,actor);
        operations.audit(actor,company,w.branchId(),"inventory.move",movement,Map.of("productId",product,"warehouseId",warehouse,"before",before.quantity(),"delta",delta,"after",balance,"cost",movementCost));
    }
}
