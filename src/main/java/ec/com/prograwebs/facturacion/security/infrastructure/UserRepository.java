package ec.com.prograwebs.facturacion.security.infrastructure;

import ec.com.prograwebs.facturacion.security.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByEmailIgnoreCase(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select u from User u where lower(u.email)=lower(:email)")
    Optional<User> lockByEmail(@org.springframework.data.repository.query.Param("email")String email);
    boolean existsByEmailIgnoreCase(String email);
}
