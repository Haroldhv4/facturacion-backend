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

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final BranchRepository branchRepository;

    public CompanyService(CompanyRepository companyRepository, BranchRepository branchRepository) {
        this.companyRepository = companyRepository;
        this.branchRepository = branchRepository;
    }

    public CompanyResponse createCompany(CompanyCreateRequest request) {
        if (companyRepository.existsByRuc(request.ruc())) {
            throw new ConflictException("A company with the supplied RUC already exists");
        }

        return CompanyResponse.from(companyRepository.save(
                new Company(request.ruc(), request.legalName(), request.tradeName())
        ));
    }

    @Transactional(readOnly = true)
    public CompanyResponse getCompany(UUID companyId) {
        return CompanyResponse.from(findCompany(companyId));
    }

    public BranchResponse createBranch(UUID companyId, BranchCreateRequest request) {
        Company company = findCompany(companyId);

        if (branchRepository.existsByCompanyIdAndCode(companyId, request.code())) {
            throw new ConflictException("A branch with the supplied code already exists for this company");
        }

        return BranchResponse.from(branchRepository.save(
                new Branch(company, request.code(), request.name(), request.address())
        ));
    }

    @Transactional(readOnly = true)
    public List<BranchResponse> listBranches(UUID companyId) {
        findCompany(companyId);
        return branchRepository.findAllByCompanyIdOrderByCode(companyId).stream()
                .map(BranchResponse::from)
                .toList();
    }

    private Company findCompany(UUID companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new NotFoundException("Company not found"));
    }
}
