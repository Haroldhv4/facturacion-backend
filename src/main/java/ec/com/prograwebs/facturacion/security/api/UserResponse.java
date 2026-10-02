package ec.com.prograwebs.facturacion.security.api;

import ec.com.prograwebs.facturacion.security.domain.User;

import java.util.UUID;

public record UserResponse(
        UUID id,
        String email,
        String fullName,
        String status,
        UUID companyId
) {
    public static UserResponse from(User user, UUID companyId) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus().name(),
                companyId
        );
    }
}
