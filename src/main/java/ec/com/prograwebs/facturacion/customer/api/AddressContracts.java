package ec.com.prograwebs.facturacion.customer.api;
import jakarta.validation.constraints.*;import java.util.UUID;
public final class AddressContracts {
 private AddressContracts(){}
 @io.swagger.v3.oas.annotations.media.Schema(name="CustomerAddressRequest") public record Request(@NotBlank @Size(max=80)String label,@NotBlank @Size(max=500)String address,@Size(max=150)String city,@Size(max=150)String province,@NotBlank @Pattern(regexp="[A-Z]{2}")String countryCode,@Size(max=20)String postalCode,boolean active,@PositiveOrZero long version){}
 public record Address(UUID id,UUID customerId,String label,String address,String city,String province,String countryCode,String postalCode,boolean active,long version){}
}
