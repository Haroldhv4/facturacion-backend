package ec.com.prograwebs.facturacion.customer.application;
import static ec.com.prograwebs.facturacion.customer.api.AddressContracts.*;
import ec.com.prograwebs.facturacion.customer.infrastructure.*;import ec.com.prograwebs.facturacion.security.application.CompanyAccess;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;import ec.com.prograwebs.facturacion.common.api.PageResponse;import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.util.*;
@Service @Transactional public class AddressService {
 private final AddressRepository repo;private final CustomerRepository customers;private final CompanyAccess access;private final OperationRepository audit;
 public AddressService(AddressRepository repo,CustomerRepository customers,CompanyAccess access,OperationRepository audit){this.repo=repo;this.customers=customers;this.access=access;this.audit=audit;}
 private void customer(UUID company,UUID id){if(customers.findByIdAndCompanyId(id,company).isEmpty())throw new NotFoundException("Customer not found");}
 @Transactional(readOnly=true)public List<Address> list(UUID company,UUID customer,int page,int size){access.require(company,"customer:read");customer(company,customer);PageResponse.validate(page,size);return repo.list(company,customer,page,size);}
 public Address save(UUID company,UUID customer,UUID id,Request r){UUID actor=access.require(company,"customer:write");customer(company,customer);if(id==null){if(r.version()!=0)throw new IllegalArgumentException("Initial version must be zero");id=UUID.randomUUID();repo.create(company,customer,id,r);}else{repo.get(company,customer,id);repo.update(company,customer,id,r);}audit.audit(actor,company,null,"customer.address.save",id,r);return repo.get(company,customer,id);}
}
