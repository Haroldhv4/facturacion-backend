package ec.com.prograwebs.facturacion.customer.application;

import ec.com.prograwebs.facturacion.customer.api.*;
import ec.com.prograwebs.facturacion.customer.domain.Customer;
import ec.com.prograwebs.facturacion.customer.infrastructure.CustomerRepository;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.common.exception.*;
import ec.com.prograwebs.facturacion.security.application.CompanyAccess;
import ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CustomerService {
    private final CustomerRepository repository;
    private final CompanyAccess access;
    private final AccessRepository audit;
    private final IdentificationPolicy identifications;
    public CustomerService(CustomerRepository repository,CompanyAccess access,AccessRepository audit,IdentificationPolicy identifications) {
        this.repository=repository; this.access=access; this.audit=audit; this.identifications=identifications;
    }
    public CustomerResponse create(UUID company,CustomerRequest r) {
        UUID actor=access.require(company,"customer:write");
        identifications.validate(r.identificationType(),r.identification());
        if(r.version()!=0 || r.status()!=Customer.Status.ACTIVE) throw new IllegalArgumentException("Create requires active status and version zero");
        var entity=repository.saveAndFlush(new Customer(company,r.personType(),r.identificationType(),r.identification(),
            r.legalName(),r.tradeName(),r.email(),r.phone(),r.address()));
        audit.audit(actor,company,"customer.create",entity.getId());
        return CustomerResponse.from(entity);
    }
    @Transactional(readOnly=true)
    public CustomerResponse get(UUID company,UUID id) {
        access.require(company,"customer:read");
        return CustomerResponse.from(find(company,id));
    }
    public CustomerResponse update(UUID company,UUID id,CustomerRequest r) {
        UUID actor=access.require(company,"customer:write");
        var entity=find(company,id);
        if(entity.getVersion()!=r.version()) throw new ConflictException("Customer changed; reload before updating");
        identifications.validate(r.identificationType(),r.identification());
        var before=CustomerResponse.from(entity);
        entity.update(r.personType(),r.identificationType(),r.identification(),r.legalName(),r.tradeName(),r.email(),r.phone(),r.address(),r.status());
        repository.flush();
        audit.auditDetail(actor,company,null,"customer.update",id,java.util.Map.of("before",before,"after",CustomerResponse.from(entity)));
        return CustomerResponse.from(entity);
    }
    @Transactional(readOnly=true)
    public PageResponse<CustomerResponse> list(UUID company,int page,int size,String query,Customer.Status status,String sort) {
        access.require(company,"customer:read"); PageResponse.validate(page,size);
        if(query.length()>100 || !java.util.Set.of("legalName","identification","createdAt").contains(sort))
            throw new IllegalArgumentException("Invalid filter or sort");
        String pattern="%"+query.trim().toLowerCase(java.util.Locale.ROOT).replace("\\","\\\\").replace("%","\\%").replace("_","\\_")+"%";
        var result=repository.findAll((root,q,cb) -> {
            var predicate=cb.and(cb.equal(root.get("companyId"),company),cb.like(cb.lower(root.get("legalName")),pattern,'\\'));
            return status==null?predicate:cb.and(predicate,cb.equal(root.get("status"),status));
        },PageRequest.of(page,size,Sort.by(sort,"id")));
        return new PageResponse<>(result.map(CustomerResponse::from).getContent(),page,size,result.getTotalElements());
    }
    private Customer find(UUID company,UUID id) {
        return repository.findByIdAndCompanyId(id,company).orElseThrow(() -> new NotFoundException("Customer not found"));
    }
}
