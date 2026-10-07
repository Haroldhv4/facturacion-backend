package ec.com.prograwebs.facturacion.sri.application;
import ec.com.prograwebs.facturacion.sri.domain.RideRenderer;
import ec.com.prograwebs.facturacion.sri.api.SriContracts.Artifact;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
@Service public class RideService {
 private final SriService sri;private final RideRenderer renderer;
 public RideService(SriService sri,RideRenderer renderer){this.sri=sri;this.renderer=renderer;}
 @Transactional(readOnly=true)public String render(UUID company,UUID id){var invoice=sri.get(company,id);if(!invoice.status().equals("AUTHORIZED"))throw new ConflictException("Authorized invoice required for RIDE");return renderer.render(sri.artifact(company,id,Artifact.GENERATED),sri.artifact(company,id,Artifact.AUTHORIZATION),invoice.environment());}
}
