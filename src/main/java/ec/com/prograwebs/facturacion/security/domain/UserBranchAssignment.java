package ec.com.prograwebs.facturacion.security.domain;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "user_branches", schema = "app")
public class UserBranchAssignment {

    @EmbeddedId
    private UserBranchId id;

    protected UserBranchAssignment() {
    }

    public UserBranchAssignment(UUID userId, UUID branchId) {
        this.id = new UserBranchId(userId, branchId);
    }

    public UserBranchId getId() {
        return id;
    }

    public record UserBranchId(UUID userId, UUID branchId) implements Serializable {
    }
}
