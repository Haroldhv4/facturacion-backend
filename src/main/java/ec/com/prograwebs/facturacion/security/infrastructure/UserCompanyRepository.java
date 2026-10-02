package ec.com.prograwebs.facturacion.security.infrastructure;

import ec.com.prograwebs.facturacion.security.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.UUID;

public interface UserCompanyRepository extends JpaRepository<UserCompanyRepository.UserCompanyAssignment, UserCompanyRepository.UserCompanyId> {

    @Query("select case when count(uc) > 0 then true else false end from UserCompanyRepository$UserCompanyAssignment uc where uc.userId = :userId and uc.companyId = :companyId")
    boolean existsAssignment(UUID userId, UUID companyId);

    record UserCompanyId(UUID userId, UUID companyId) {}

    record UserCompanyAssignment(User userId, UUID companyId) {}
}
