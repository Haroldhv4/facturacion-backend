package ec.com.prograwebs.facturacion.company.infrastructure;

import ec.com.prograwebs.facturacion.company.domain.Branch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface BranchRepository extends JpaRepository<Branch, UUID> {
    java.util.Optional<Branch> findByIdAndCompanyId(UUID id,UUID companyId);
    List<Branch> findAllByCompanyIdOrderByCode(UUID companyId);
    org.springframework.data.domain.Page<Branch> findAllByCompanyId(UUID companyId,org.springframework.data.domain.Pageable pageable);
    boolean existsByCompanyIdAndCode(UUID companyId, String code);
}
