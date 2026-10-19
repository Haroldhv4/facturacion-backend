package ec.com.prograwebs.facturacion.security.api;
import ec.com.prograwebs.facturacion.security.application.InvitationService;import ec.com.prograwebs.facturacion.security.infrastructure.InvitationRepository;
import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.*;
@RestController @RequestMapping("/api/v1")public class InvitationController {
 private final InvitationService service;public InvitationController(InvitationService service){this.service=service;}
 @io.swagger.v3.oas.annotations.media.Schema(name="InvitationRequest") public record Request(@NotBlank @Email @Size(max=254)String email){}
 public record Created(UUID id){}
 @PostMapping("/companies/{company}/invitations")@ResponseStatus(HttpStatus.CREATED)public Created invite(@PathVariable UUID company,@Valid @RequestBody Request r){return new Created(service.invite(company,r.email()));}
 @DeleteMapping("/companies/{company}/invitations/{id}")@ResponseStatus(HttpStatus.NO_CONTENT)public void revoke(@PathVariable UUID company,@PathVariable UUID id){service.revoke(company,id);}
 @GetMapping("/me/invitations")public List<InvitationRepository.Invitation> list(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(page,size);}
 @PostMapping("/me/invitations/{id}/accept")@ResponseStatus(HttpStatus.NO_CONTENT)public void accept(@PathVariable UUID id){service.accept(id);}
}
