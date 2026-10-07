package ec.com.prograwebs.facturacion.security.api;
import ec.com.prograwebs.facturacion.security.application.AccountService;import ec.com.prograwebs.facturacion.security.infrastructure.AccountRepository;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;
import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;import java.util.*;
@RestController @RequestMapping("/api/v1")public class AccountController {
 private final AccountService service;public AccountController(AccountService service){this.service=service;}
 public record Password(@NotBlank @Size(max=72)String currentPassword,@NotBlank @Size(min=12,max=72)String newPassword){@Override public String toString(){return "Password[REDACTED]";}}
 @PutMapping("/me/password")@ResponseStatus(HttpStatus.NO_CONTENT)public void password(@Valid @RequestBody Password r){service.password(r.currentPassword(),r.newPassword());}
 @GetMapping("/me/sessions")public List<AccountRepository.Session> sessions(@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.sessions(page,size);}
 @DeleteMapping("/me/sessions/{id}")@ResponseStatus(HttpStatus.NO_CONTENT)public void revoke(@PathVariable UUID id){service.revoke(id);}
 @DeleteMapping("/me/sessions")@ResponseStatus(HttpStatus.NO_CONTENT)public void revokeAll(){service.revokeAll();}
 @GetMapping("/companies/{company}/roles")public List<AccountRepository.Role> roles(@PathVariable UUID company){return service.roles(company);}
 @DeleteMapping("/companies/{company}/members/{user}/branches/{branch}")@ResponseStatus(HttpStatus.NO_CONTENT)public void removeBranch(@PathVariable UUID company,@PathVariable UUID user,@PathVariable UUID branch){service.removeBranch(company,user,branch);}
 @DeleteMapping("/companies/{company}/members/{user}")@ResponseStatus(HttpStatus.NO_CONTENT)public void removeMember(@PathVariable UUID company,@PathVariable UUID user){service.removeMember(company,user);}
}
