package ec.com.prograwebs.facturacion.security.infrastructure;

import ec.com.prograwebs.facturacion.security.domain.UserBranchAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface UserBranchRepository extends JpaRepository<UserBranchAssignment, UserBranchAssignment.UserBranchId> {
    boolean existsByIdUserIdAndIdBranchId(UUID userId, UUID branchId);
}
