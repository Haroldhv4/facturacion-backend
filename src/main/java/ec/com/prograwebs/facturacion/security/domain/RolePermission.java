package ec.com.prograwebs.facturacion.security.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name="role_permissions",schema="app")
public class RolePermission {
    @EmbeddedId private Id id;
    protected RolePermission() { }
    public RolePermission(UUID role, UUID permission) { id=new Id(role,permission); }
    public Id getId() { return id; }
    @Embeddable
    public record Id(@Column(name="role_id") UUID roleId,
                     @Column(name="permission_id") UUID permissionId) implements Serializable { }
}
