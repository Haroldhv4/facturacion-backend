package ec.com.prograwebs.facturacion.customer.api;

import ec.com.prograwebs.facturacion.customer.domain.Customer.*;
import jakarta.validation.constraints.*;

public record CustomerRequest(@NotNull PersonType personType,@NotNull IdentificationType identificationType,
    @NotBlank @Size(max=30) String identification,@NotBlank @Size(max=300) String legalName,
    @Size(max=300) String tradeName,@Email @Size(max=254) String email,@Size(max=40) String phone,
    @Size(max=500) String address,@NotNull Status status,@PositiveOrZero long version) { }
