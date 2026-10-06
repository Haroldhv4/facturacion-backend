package ec.com.prograwebs.facturacion.customer.api;

import ec.com.prograwebs.facturacion.customer.domain.Customer;
import java.util.UUID;

public record CustomerResponse(UUID id,UUID companyId,Customer.PersonType personType,
    Customer.IdentificationType identificationType,String identification,String legalName,String tradeName,
    String email,String phone,String address,Customer.Status status,long version) {
    public static CustomerResponse from(Customer c) {
        return new CustomerResponse(c.getId(),c.getCompanyId(),c.getPersonType(),c.getIdentificationType(),
            c.getIdentification(),c.getLegalName(),c.getTradeName(),c.getEmail(),c.getPhone(),c.getAddress(),c.getStatus(),c.getVersion());
    }
}
