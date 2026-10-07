package ec.com.prograwebs.facturacion.company.api;

import ec.com.prograwebs.facturacion.company.domain.Branch;

import java.util.UUID;

public record BranchResponse(
        UUID id,
        UUID companyId,
        String code,
        String name,
        String address,
        String status,long version
) {
    public static BranchResponse from(Branch branch) {
        return new BranchResponse(
                branch.getId(),
                branch.getCompany().getId(),
                branch.getCode(),
                branch.getName(),
                branch.getAddress(),
                branch.getStatus().name(),branch.getVersion()
        );
    }
}
