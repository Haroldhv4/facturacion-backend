package ec.com.prograwebs.facturacion.security.api;

import ec.com.prograwebs.facturacion.security.application.MembershipService;
import ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class MembershipController {
    private final MembershipService service;
    public MembershipController(MembershipService service) { this.service=service; }
    public record RoleRequest(@NotBlank @Size(max=50) String roleCode) { }
    @GetMapping("/me/companies") public List<AccessRepository.CompanyContext> contexts() { return service.contexts(); }
    @PutMapping("/companies/{company}/members/{user}/roles") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assign(@PathVariable UUID company,@PathVariable UUID user,@Valid @RequestBody RoleRequest request) {
        service.assignRole(company,user,request.roleCode());
    }
    @DeleteMapping("/companies/{company}/members/{user}/roles/{code}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable UUID company,@PathVariable UUID user,@PathVariable String code) {
        service.removeRole(company,user,code);
    }
    @PutMapping("/companies/{company}/members/{user}/branches/{branch}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void assignBranch(@PathVariable UUID company,@PathVariable UUID user,@PathVariable UUID branch) {
        service.assignBranch(company,user,branch);
    }
    @GetMapping("/companies/{company}/members")
    public ec.com.prograwebs.facturacion.common.api.PageResponse<AccessRepository.Member> members(@PathVariable UUID company,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.members(company,page,size);
    }
    @GetMapping("/companies/{company}/audit")
    public ec.com.prograwebs.facturacion.common.api.PageResponse<AccessRepository.AuditEvent> audit(@PathVariable UUID company,
            @RequestParam(defaultValue="0") int page,@RequestParam(defaultValue="20") int size) {
        return service.audit(company,page,size);
    }
}
