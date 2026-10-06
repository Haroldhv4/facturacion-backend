package ec.com.prograwebs.facturacion.security.domain;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name = "user_branches", schema = "app")
public class UserBranchAssignment {

    @EmbeddedId
    private UserBranchId id;

    @Column(name = "company_id", nullable = false)
    private UUID companyId;

    protected UserBranchAssignment() {
    }

    public UserBranchAssignment(UUID userId, UUID branchId, UUID companyId) {
        this.id = new UserBranchId(userId, branchId);
        this.companyId = companyId;
    }

    public UserBranchId getId() {
        return id;
    }

    @Embeddable
    public record UserBranchId(
            @Column(name = "user_id", nullable = false) UUID userId,
            @Column(name = "branch_id", nullable = false) UUID branchId) implements Serializable {
    }
}
