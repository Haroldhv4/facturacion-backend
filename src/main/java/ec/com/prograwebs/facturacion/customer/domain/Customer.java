package ec.com.prograwebs.facturacion.customer.domain;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name="customers",schema="app")
public class Customer {
    public enum PersonType { NATURAL, LEGAL }
    public enum IdentificationType { RUC, CEDULA, PASSPORT, FOREIGN }
    public enum Status { ACTIVE, INACTIVE }
    @Id @UuidGenerator private UUID id;
    @Column(name="company_id",nullable=false) private UUID companyId;
    @Enumerated(EnumType.STRING) @Column(name="person_type",nullable=false,length=20) private PersonType personType;
    @Enumerated(EnumType.STRING) @Column(name="identification_type",nullable=false,length=20) private IdentificationType identificationType;
    @Column(nullable=false,length=30) private String identification;
    @Column(name="legal_name",nullable=false,length=300) private String legalName;
    @Column(name="trade_name",length=300) private String tradeName;
    @Column(length=254) private String email;
    @Column(length=40) private String phone;
    @Column(length=500) private String address;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) private Status status;
    @Version private long version;
    @Column(name="created_at",nullable=false) private OffsetDateTime createdAt;
    @Column(name="updated_at",nullable=false) private OffsetDateTime updatedAt;
    protected Customer() { }
    public Customer(UUID companyId,PersonType personType,IdentificationType identificationType,String identification,
                    String legalName,String tradeName,String email,String phone,String address) {
        this.companyId=companyId;
        update(personType,identificationType,identification,legalName,tradeName,email,phone,address,Status.ACTIVE);
    }
    public void update(PersonType personType,IdentificationType identificationType,String identification,
                       String legalName,String tradeName,String email,String phone,String address,Status status) {
        this.personType=personType; this.identificationType=identificationType; this.identification=identification.trim();
        this.legalName=legalName.trim(); this.tradeName=trim(tradeName); this.email=trim(email);
        this.phone=trim(phone); this.address=trim(address); this.status=status;
    }
    private static String trim(String text) { return text==null?null:text.trim(); }
    @PrePersist void create() { createdAt=OffsetDateTime.now(ZoneOffset.UTC); updatedAt=createdAt; }
    @PreUpdate void updateTime() { updatedAt=OffsetDateTime.now(ZoneOffset.UTC); }
    public UUID getId() { return id; }
    public UUID getCompanyId() { return companyId; }
    public PersonType getPersonType() { return personType; }
    public IdentificationType getIdentificationType() { return identificationType; }
    public String getIdentification() { return identification; }
    public String getLegalName() { return legalName; }
    public String getTradeName() { return tradeName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public Status getStatus() { return status; }
    public long getVersion() { return version; }
}
