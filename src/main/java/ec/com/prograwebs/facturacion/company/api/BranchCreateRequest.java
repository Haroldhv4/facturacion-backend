package ec.com.prograwebs.facturacion.company.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record BranchCreateRequest(
        @NotBlank
        @Pattern(regexp = "\\d{3}", message = "code must contain exactly 3 digits")
        String code,

        @NotBlank
        @Size(max = 150)
        String name,

        @Size(max = 300)
        String address
) {
}
