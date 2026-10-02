package ec.com.prograwebs.facturacion.security.infrastructure;

import ec.com.prograwebs.facturacion.security.domain.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {
    boolean existsByCode(String code);
}
