package ec.com.prograwebs.facturacion.security.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.UUID;

@Entity
@Table(name="company_user_roles",schema="app")
public class CompanyUserRole {
    @EmbeddedId private Id id;
    protected CompanyUserRole() { }
    public CompanyUserRole(UUID user,UUID company,UUID role) { id=new Id(user,company,role); }
    public Id getId() { return id; }
    @Embeddable
    public record Id(@Column(name="user_id") UUID userId,
                     @Column(name="company_id") UUID companyId,
                     @Column(name="role_id") UUID roleId) implements Serializable { }
}
