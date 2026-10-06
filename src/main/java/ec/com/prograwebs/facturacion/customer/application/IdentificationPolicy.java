package ec.com.prograwebs.facturacion.customer.application;

import ec.com.prograwebs.facturacion.customer.domain.Customer.IdentificationType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class IdentificationPolicy {
    private final Map<IdentificationType,Pattern> formats;
    public IdentificationPolicy(@Value("${app.identification.ruc-pattern:[0-9]{13}}") String ruc,
                                @Value("${app.identification.cedula-pattern:[0-9]{10}}") String cedula,
                                @Value("${app.identification.foreign-pattern:[A-Za-z0-9 -]{3,30}}") String foreign) {
        formats=Map.of(IdentificationType.RUC,Pattern.compile(ruc),IdentificationType.CEDULA,Pattern.compile(cedula),
            IdentificationType.PASSPORT,Pattern.compile(foreign),IdentificationType.FOREIGN,Pattern.compile(foreign));
    }
    public void validate(IdentificationType type,String identification) {
        if (type==null || identification==null || !formats.get(type).matcher(identification.trim()).matches())
            throw new IllegalArgumentException("Invalid identification format");
    }
}
