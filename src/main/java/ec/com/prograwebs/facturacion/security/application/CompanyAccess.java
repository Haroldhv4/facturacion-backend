package ec.com.prograwebs.facturacion.security.application;

import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CompanyAccess {
    private final AccessRepository repository;
    public CompanyAccess(AccessRepository repository) { this.repository = repository; }

    public UUID currentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof UUID id)) {
            throw new AuthenticationCredentialsNotFoundException("Authentication required");
        }
        return id;
    }

    public UUID require(UUID company, String permission) {
        UUID user = currentUser();
        if (!repository.isMember(user, company)) throw new NotFoundException("Company not found");
        if (!repository.hasPermission(user, company, permission))
            throw new AccessDeniedException("Insufficient permission");
        return user;
    }
}
