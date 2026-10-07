package ec.com.prograwebs.facturacion.sri.infrastructure;
import ec.com.prograwebs.facturacion.sri.application.SriService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;
@Configuration @EnableScheduling @ConditionalOnProperty(name="app.sri.worker-enabled",havingValue="true")
public class SriRetryWorker {
 private final SriService service;public SriRetryWorker(SriService service){this.service=service;}
 @Scheduled(fixedDelayString="${app.sri.worker-delay-ms:30000}")public void retry(){
  // Each call has its own transaction and SKIP LOCKED claim; no shared user session.
  for(int i=0;i<10;i++)if(!service.processDue())break;
 }
}
