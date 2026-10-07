package ec.com.prograwebs.facturacion.company.api;
import jakarta.validation.constraints.*;
import ec.com.prograwebs.facturacion.company.domain.*;
public final class OrganizationUpdates {
 private OrganizationUpdates(){}
 public record CompanyUpdate(@NotBlank @Size(max=200)String legalName,@Size(max=200)String tradeName,@NotNull CompanyStatus status,@PositiveOrZero long version){}
 public record BranchUpdate(@NotBlank @Size(max=150)String name,@Size(max=300)String address,@NotNull BranchStatus status,@PositiveOrZero long version){}
}
