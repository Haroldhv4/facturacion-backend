package ec.com.prograwebs.facturacion.security.api;

import ec.com.prograwebs.facturacion.security.application.CompanyAccess;
import ec.com.prograwebs.facturacion.security.application.TokenService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final TokenService tokens;
    private final CompanyAccess access;
    public AuthController(TokenService tokens, CompanyAccess access) { this.tokens=tokens; this.access=access; }
    public record Login(@NotBlank @Email @Size(max=254) String email,
                        @NotBlank @Size(max=72) String password) {
        @Override public String toString() { return "Login[REDACTED]"; }
    }
    public record Refresh(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{43}") String refreshToken) {
        @Override public String toString() { return "Refresh[REDACTED]"; }
    }
    @io.swagger.v3.oas.annotations.Operation(security = {})
    @PostMapping("/login") public TokenService.Tokens login(@Valid @RequestBody Login request) {
        return tokens.login(request.email(),request.password());
    }
    @io.swagger.v3.oas.annotations.Operation(security = {})
    @PostMapping("/refresh") public TokenService.Tokens refresh(@Valid @RequestBody Refresh request) {
        return tokens.refresh(request.refreshToken());
    }
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader("Authorization") String authorization) {
        tokens.logout(access.currentUser(),authorization.substring(7));
    }
}
