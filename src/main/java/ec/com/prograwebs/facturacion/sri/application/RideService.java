package ec.com.prograwebs.facturacion.sri.application;
import ec.com.prograwebs.facturacion.sri.domain.RideRenderer;
import ec.com.prograwebs.facturacion.sri.api.SriContracts.Artifact;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
@Service public class RideService {
 private final SriService sri;private final RideRenderer renderer;private final ec.com.prograwebs.facturacion.sri.domain.PdfRideRenderer pdf;
 public RideService(SriService sri,RideRenderer renderer,ec.com.prograwebs.facturacion.sri.domain.PdfRideRenderer pdf){this.sri=sri;this.renderer=renderer;this.pdf=pdf;}
 @Transactional(readOnly=true)public byte[] renderPdf(UUID company,UUID id){var invoice=sri.get(company,id);if(!invoice.status().equals("AUTHORIZED"))throw new ConflictException("Authorized invoice required for RIDE");return pdf.render(sri.artifact(company,id,Artifact.GENERATED),sri.artifact(company,id,Artifact.AUTHORIZATION),invoice.environment());}
 @Transactional(readOnly=true)public String render(UUID company,UUID id){var invoice=sri.get(company,id);if(!invoice.status().equals("AUTHORIZED"))throw new ConflictException("Authorized invoice required for RIDE");return renderer.render(sri.artifact(company,id,Artifact.GENERATED),sri.artifact(company,id,Artifact.AUTHORIZATION),invoice.environment());}
}
