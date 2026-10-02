package ec.com.prograwebs.facturacion.security.infrastructure;

import ec.com.prograwebs.facturacion.security.domain.UserCompanyAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserCompanyRepository extends JpaRepository<UserCompanyAssignment, UserCompanyAssignment.UserCompanyId> {
    boolean existsByIdUserIdAndIdCompanyId(UUID userId, UUID companyId);
}
