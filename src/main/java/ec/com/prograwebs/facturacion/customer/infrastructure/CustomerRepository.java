package ec.com.prograwebs.facturacion.customer.infrastructure;

import ec.com.prograwebs.facturacion.customer.domain.Customer;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CustomerRepository extends JpaRepository<Customer,UUID>, JpaSpecificationExecutor<Customer> {
    Optional<Customer> findByIdAndCompanyId(UUID id,UUID companyId);
}
