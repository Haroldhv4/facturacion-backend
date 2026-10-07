package ec.com.prograwebs.facturacion.company.application;

import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import ec.com.prograwebs.facturacion.company.api.BranchCreateRequest;
import ec.com.prograwebs.facturacion.company.api.BranchResponse;
import ec.com.prograwebs.facturacion.company.api.CompanyCreateRequest;
import ec.com.prograwebs.facturacion.company.api.CompanyResponse;
import ec.com.prograwebs.facturacion.company.domain.Branch;
import ec.com.prograwebs.facturacion.company.domain.Company;
import ec.com.prograwebs.facturacion.company.infrastructure.BranchRepository;
import ec.com.prograwebs.facturacion.company.infrastructure.CompanyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ec.com.prograwebs.facturacion.security.application.CompanyAccess;
import ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository;
import ec.com.prograwebs.facturacion.security.infrastructure.UserCompanyRepository;
import ec.com.prograwebs.facturacion.security.domain.UserCompanyAssignment;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;
    private final CompanyAccess access;
    private final AccessRepository grants;
    private final UserCompanyRepository members;

    public CompanyService(CompanyRepository companyRepository, BranchRepository branchRepository,
                          CompanyAccess access, AccessRepository grants, UserCompanyRepository members) {
        this.companyRepository = companyRepository;
        this.branchRepository = branchRepository;
        this.access=access;
        this.grants=grants;
        this.members=members;
    }

    public CompanyResponse createCompany(CompanyCreateRequest request) {
        UUID user=access.currentUser();
        if (companyRepository.existsByRuc(request.ruc())) {
            throw new ConflictException("A company with the supplied RUC already exists");
        }

        Company company=companyRepository.saveAndFlush(
                new Company(request.ruc(), request.legalName(), request.tradeName())
        );
        members.saveAndFlush(new UserCompanyAssignment(user,company.getId()));
        grants.assignAdministrator(user,company.getId());
        grants.audit(user,company.getId(),"company.create",company.getId());
        return CompanyResponse.from(company);
    }

    @Transactional(readOnly = true)
    public CompanyResponse getCompany(UUID companyId) {
        access.require(companyId,"company:read");
        return CompanyResponse.from(findCompany(companyId));
    }

    public BranchResponse createBranch(UUID companyId, BranchCreateRequest request) {
        UUID user=access.require(companyId,"branch:write");
        Company company = findCompany(companyId);

        if (branchRepository.existsByCompanyIdAndCode(companyId, request.code())) {
            throw new ConflictException("A branch with the supplied code already exists for this company");
        }

        Branch branch=branchRepository.saveAndFlush(
                new Branch(company, request.code(), request.name(), request.address())
        );
        grants.audit(user,companyId,"branch.create",branch.getId());
        return BranchResponse.from(branch);
    }

    @Transactional(readOnly = true)
    public ec.com.prograwebs.facturacion.common.api.PageResponse<BranchResponse> listBranches(UUID companyId,int page,int size) {
        access.require(companyId,"branch:read");
        ec.com.prograwebs.facturacion.common.api.PageResponse.validate(page,size);
        findCompany(companyId);
        var result=branchRepository.findAllByCompanyId(companyId,org.springframework.data.domain.PageRequest.of(page,size,
            org.springframework.data.domain.Sort.by("code","id")));
        return new ec.com.prograwebs.facturacion.common.api.PageResponse<>(result.map(BranchResponse::from).getContent(),
            page,size,result.getTotalElements());
    }

    private Company findCompany(UUID companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found"));
    }
    private UUID requireManagement(UUID company){UUID actor=access.currentUser();if(!grants.isMemberIncludingInactiveCompany(actor,company))throw new NotFoundException("Company not found");if(!grants.hasPermission(actor,company,"company:write"))throw new org.springframework.security.access.AccessDeniedException("Insufficient permission");return actor;}
    @Transactional(readOnly=true)public CompanyResponse management(UUID company){requireManagement(company);return CompanyResponse.from(findCompany(company));}
    public CompanyResponse updateCompany(UUID company,ec.com.prograwebs.facturacion.company.api.OrganizationUpdates.CompanyUpdate r){UUID actor=requireManagement(company);grants.lockCompany(company);requireManagement(company);var entity=findCompany(company);if(entity.getVersion()!=r.version())throw new ConflictException("Company version changed");var before=CompanyResponse.from(entity);entity.update(r.legalName(),r.tradeName(),r.status());companyRepository.saveAndFlush(entity);grants.auditDetail(actor,company,null,"company.update",company,java.util.Map.of("before",before,"after",CompanyResponse.from(entity)));return CompanyResponse.from(entity);}
    public BranchResponse updateBranch(UUID company,UUID branch,ec.com.prograwebs.facturacion.company.api.OrganizationUpdates.BranchUpdate r){UUID actor=access.require(company,"branch:write");grants.lockCompany(company);access.require(company,"branch:write");var entity=branchRepository.findByIdAndCompanyId(branch,company).orElseThrow(()->new NotFoundException("Branch not found"));if(entity.getVersion()!=r.version())throw new ConflictException("Branch version changed");var before=BranchResponse.from(entity);entity.update(r.name(),r.address(),r.status());branchRepository.saveAndFlush(entity);grants.auditDetail(actor,company,branch,"branch.update",branch,java.util.Map.of("before",before,"after",BranchResponse.from(entity)));return BranchResponse.from(entity);}
}
