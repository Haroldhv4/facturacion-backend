package ec.com.prograwebs.facturacion.company.api;

import ec.com.prograwebs.facturacion.company.application.CompanyService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/companies")
public class CompanyController {

    private final CompanyService companyService;

    public CompanyController(CompanyService companyService) {
        this.companyService = companyService;
    }

    @PostMapping
    public ResponseEntity<CompanyResponse> createCompany(@Valid @RequestBody CompanyCreateRequest request) {
        CompanyResponse response = companyService.createCompany(request);
        return ResponseEntity.created(URI.create("/api/v1/companies/" + response.id())).body(response);
    }

    @GetMapping("/{companyId}")
    public CompanyResponse getCompany(@PathVariable UUID companyId) {
        return companyService.getCompany(companyId);
    }
    @GetMapping("/{companyId}/settings")public CompanyResponse settings(@PathVariable UUID companyId){return companyService.management(companyId);}
    @PutMapping("/{companyId}")public CompanyResponse update(@PathVariable UUID companyId,@Valid @RequestBody OrganizationUpdates.CompanyUpdate request){return companyService.updateCompany(companyId,request);}
    @PutMapping("/{companyId}/branches/{branch}")public BranchResponse updateBranch(@PathVariable UUID companyId,@PathVariable UUID branch,@Valid @RequestBody OrganizationUpdates.BranchUpdate request){return companyService.updateBranch(companyId,branch,request);}

    @PostMapping("/{companyId}/branches")
    public ResponseEntity<BranchResponse> createBranch(
            @PathVariable UUID companyId,
            @Valid @RequestBody BranchCreateRequest request) {

        BranchResponse response = companyService.createBranch(companyId, request);
        return ResponseEntity.created(
                URI.create("/api/v1/companies/" + companyId + "/branches/" + response.id())
        ).body(response);
    }

    @GetMapping("/{companyId}/branches")
    public ec.com.prograwebs.facturacion.common.api.PageResponse<BranchResponse> listBranches(@PathVariable UUID companyId,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return companyService.listBranches(companyId,page,size);
    }
}
