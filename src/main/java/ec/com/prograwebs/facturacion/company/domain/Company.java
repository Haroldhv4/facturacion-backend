package ec.com.prograwebs.facturacion.company.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.UuidGenerator;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

@Entity
@Table(name = "companies", schema = "app")
public class Company {

    @Id
    @UuidGenerator
    private UUID id;

    @Column(nullable = false, length = 13, unique = true)
    private String ruc;

    @Column(name = "legal_name", nullable = false, length = 200)
    private String legalName;

    @Column(name = "trade_name", length = 200)
    private String tradeName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CompanyStatus status;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Company() {
    }
    @jakarta.persistence.Version
    private long version;
    public long getVersion(){return version;}
    public void update(String legalName,String tradeName,CompanyStatus status){this.legalName=legalName;this.tradeName=tradeName;this.status=status;}

    public Company(String ruc, String legalName, String tradeName) {
        this.ruc = ruc;
        this.legalName = legalName;
        this.tradeName = tradeName;
        this.status = CompanyStatus.ACTIVE;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public UUID getId() { return id; }
    public String getRuc() { return ruc; }
    public String getLegalName() { return legalName; }
    public String getTradeName() { return tradeName; }
    public CompanyStatus getStatus() { return status; }
}
