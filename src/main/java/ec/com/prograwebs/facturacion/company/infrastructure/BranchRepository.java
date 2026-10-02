package ec.com.prograwebs.facturacion.company.infrastructure;

import ec.com.prograwebs.facturacion.company.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    List<Branch> findAllByCompanyIdOrderByCode(UUID companyId);
    boolean existsByCompanyIdAndCode(UUID companyId, String code);
}
