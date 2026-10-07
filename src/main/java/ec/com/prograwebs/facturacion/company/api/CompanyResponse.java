package ec.com.prograwebs.facturacion.company.api;

import ec.com.prograwebs.facturacion.company.domain.Company;

import java.util.UUID;

public record CompanyResponse(
        UUID id,
        String ruc,
        String legalName,
        String tradeName,
        String status,long version
) {
    public static CompanyResponse from(Company company) {
        return new CompanyResponse(
                company.getId(),
                company.getRuc(),
                company.getLegalName(),
                company.getTradeName(),
                company.getStatus().name(),company.getVersion()
        );
    }
}
