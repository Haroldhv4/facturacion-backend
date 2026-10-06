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
}
