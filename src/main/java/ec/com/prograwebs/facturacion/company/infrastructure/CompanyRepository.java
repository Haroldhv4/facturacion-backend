package ec.com.prograwebs.facturacion.company.infrastructure;

import ec.com.prograwebs.facturacion.company.domain.Company;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CompanyRepository extends JpaRepository<Company, UUID> {
    Optional<Company> findByRuc(String ruc);
    boolean existsByRuc(String ruc);
}
