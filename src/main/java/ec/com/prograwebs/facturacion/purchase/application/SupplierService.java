package ec.com.prograwebs.facturacion.purchase.application;
import static ec.com.prograwebs.facturacion.purchase.api.SupplierContracts.*;
import ec.com.prograwebs.facturacion.purchase.infrastructure.SupplierRepository;
import ec.com.prograwebs.facturacion.security.application.CompanyAccess;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.customer.application.IdentificationPolicy;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.util.*;
@Service @Transactional public class SupplierService {
 private final SupplierRepository repo;private final CompanyAccess access;private final OperationRepository audit;private final IdentificationPolicy policy;
 public SupplierService(SupplierRepository repo,CompanyAccess access,OperationRepository audit,IdentificationPolicy policy){this.repo=repo;this.access=access;this.audit=audit;this.policy=policy;}
 public Supplier save(UUID company,UUID id,Request r){UUID actor=access.require(company,"purchase:write");boolean create=id==null;
  if(create){id=UUID.randomUUID();if(r.version()!=0)throw new IllegalArgumentException("Initial version must be zero");}else repo.get(company,id);
  policy.validate(r.identificationType(),r.identification());repo.save(company,id,r,create);audit.audit(actor,company,null,"supplier.save",id,r);return repo.get(company,id);}
 @Transactional(readOnly=true)public Supplier get(UUID c,UUID id){access.require(c,"purchase:read");return repo.get(c,id);}
 @Transactional(readOnly=true)public List<Supplier> list(UUID c,int page,int size){access.require(c,"purchase:read");PageResponse.validate(page,size);return repo.list(c,page,size);}
}
