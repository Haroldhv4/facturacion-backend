package ec.com.prograwebs.facturacion.security.infrastructure;

import ec.com.prograwebs.facturacion.security.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {
    boolean existsByCode(String code);
}
