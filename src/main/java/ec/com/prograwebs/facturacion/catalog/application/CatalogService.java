package ec.com.prograwebs.facturacion.catalog.application;

import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import ec.com.prograwebs.facturacion.catalog.infrastructure.CatalogRepository;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.security.application.CompanyAccess;
import ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
@Transactional
public class CatalogService {
    private final CatalogRepository repo; private final CompanyAccess access; private final AccessRepository audit;
    public CatalogService(CatalogRepository repo,CompanyAccess access,AccessRepository audit) { this.repo=repo;this.access=access;this.audit=audit; }
    public Lookup saveLookup(UUID company,LookupKind kind,UUID id,LookupRequest r) {
        UUID actor=access.require(company,"catalog:write"); boolean create=id==null;
        if(create) id=UUID.randomUUID(); else if(!repo.lookup(company,kind,id).code().equals(r.code())) throw new ConflictException("Code is immutable");
        repo.saveLookup(company,id,kind,r,create); audit.audit(actor,company,"catalog."+kind+".save",id); return repo.lookup(company,kind,id);
    }
    @Transactional(readOnly=true) public List<Lookup> lookups(UUID company,LookupKind kind,int page,int size) {
        access.require(company,"catalog:read");PageResponse.validate(page,size);return repo.lookups(company,kind,page,size);
    }
    public Tax createTax(UUID company,TaxRequest r) {
        UUID actor=access.require(company,"catalog:write");audit.lockCompany(company);
        if(r.validTo()!=null && r.validTo().isBefore(r.validFrom())) throw new IllegalArgumentException("Invalid validity interval");
        if(repo.overlap(company,r)) throw new ConflictException("Tax validity overlaps existing code");
        UUID id=UUID.randomUUID();repo.createTax(company,id,r);audit.audit(actor,company,"tax.create",id);return repo.tax(company,id);
    }
    @Transactional(readOnly=true) public List<Tax> taxes(UUID company,int page,int size) { access.require(company,"catalog:read");PageResponse.validate(page,size);return repo.taxes(company,page,size); }
    public Product saveProduct(UUID company,UUID id,ProductRequest r) {
        UUID actor=access.require(company,"catalog:write");boolean create=id==null;
        if(create) { id=UUID.randomUUID();if(r.version()!=0) throw new ConflictException("Initial version must be zero"); }
        else if(repo.product(company,id).kind()!=r.kind()) throw new ConflictException("Product kind is immutable");
        if(!repo.lookup(company,LookupKind.categories,r.categoryId()).active() || !repo.lookup(company,LookupKind.units,r.unitId()).active()) throw new ConflictException("Inactive category or unit");
        if(new HashSet<>(r.taxRateIds()).size()!=r.taxRateIds().size()) throw new IllegalArgumentException("Duplicate tax");
        var codes=new HashSet<String>();
        for(UUID tax:r.taxRateIds()) if(!codes.add(repo.tax(company,tax).sriTaxCode())) throw new ConflictException("Only one rate per tax type");
        if(!repo.saveProduct(company,id,r,create)) throw new ConflictException("Product changed; reload");
        repo.price(company,id,actor,r.price());audit.audit(actor,company,"product.save",id);return repo.product(company,id);
    }
    @Transactional(readOnly=true) public Product get(UUID company,UUID id) { access.require(company,"catalog:read");return repo.product(company,id); }
    @Transactional(readOnly=true) public PageResponse<Product> list(UUID company,int page,int size,String q) {
        access.require(company,"catalog:read");PageResponse.validate(page,size);if(q.length()>100)throw new IllegalArgumentException("Query too long");return repo.products(company,page,size,q);
    }
    @Transactional(readOnly=true) public List<Price> prices(UUID company,UUID id,int page,int size) {
        get(company,id);PageResponse.validate(page,size);return repo.prices(company,id,page,size);
    }
}
