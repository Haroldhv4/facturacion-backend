package ec.com.prograwebs.facturacion.security.domain;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "user_companies", schema = "app")
public class UserCompanyAssignment {

    @EmbeddedId
    private UserCompanyId id;

    protected UserCompanyAssignment() {
    }

    public UserCompanyAssignment(UUID userId, UUID companyId) {
        this.id = new UserCompanyId(userId, companyId);
    }

    public UserCompanyId getId() {
        return id;
    }

    public record UserCompanyId(UUID userId, UUID companyId) implements Serializable {
    }
}
