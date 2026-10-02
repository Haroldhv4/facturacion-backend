package ec.com.prograwebs.facturacion.company.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyCreateRequest(
        @NotBlank
        @Pattern(regexp = "\\d{13}", message = "ruc must contain exactly 13 digits")
        String ruc,

        @NotBlank
        @Size(max = 200)
        String legalName,

        @Size(max = 200)
        String tradeName
) {
}
