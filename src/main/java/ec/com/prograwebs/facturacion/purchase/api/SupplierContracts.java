package ec.com.prograwebs.facturacion.purchase.api;
import ec.com.prograwebs.facturacion.customer.domain.Customer.IdentificationType;
import jakarta.validation.constraints.*;import java.util.UUID;
public final class SupplierContracts {
 private SupplierContracts(){}
 @io.swagger.v3.oas.annotations.media.Schema(name="SupplierRequest") public record Request(@NotNull IdentificationType identificationType,@NotBlank @Size(max=30)String identification,
  @NotBlank @Size(max=300)String legalName,@Email @Size(max=254)String email,@Size(max=40)String phone,
  @Size(max=500)String address,boolean active,@PositiveOrZero long version){}
 public record Supplier(UUID id,IdentificationType identificationType,String identification,String legalName,String email,String phone,String address,boolean active,long version){}
}
