package ec.com.prograwebs.facturacion.sri.infrastructure;
import ec.com.prograwebs.facturacion.sri.domain.SriGateway;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component public class SoapSriGateway implements SriGateway {
 private final boolean enabled,productionEnabled;
 private final HttpClient client;
 @org.springframework.beans.factory.annotation.Autowired
 public SoapSriGateway(@Value("${app.sri.network-enabled:false}")boolean enabled,@Value("${app.sri.production-enabled:false}")boolean productionEnabled){this(enabled,productionEnabled,HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NEVER).build());}
 SoapSriGateway(boolean enabled,boolean productionEnabled,HttpClient client){this.enabled=enabled;this.productionEnabled=productionEnabled;this.client=client;}
 public Reply receive(int environment,String xml){return invoke(environment,"RecepcionComprobantesOffline","http://ec.gob.sri.ws.recepcion","validarComprobante","xml",Base64.getEncoder().encodeToString(xml.getBytes(StandardCharsets.UTF_8)));}
 public Reply authorize(int environment,String key){if(!key.matches("[0-9]{49}"))throw new IllegalArgumentException("Invalid access key");return invoke(environment,"AutorizacionComprobantesOffline","http://ec.gob.sri.ws.autorizacion","autorizacionComprobante","claveAccesoComprobante",key);}
 private Reply invoke(int environment,String service,String namespace,String method,String parameter,String value){
  if(!enabled||environment!=1)throw new IllegalStateException("SRI network access is disabled for this environment");
  if(environment!=1&&environment!=2)throw new IllegalArgumentException("Invalid SRI environment");
  String envelope="<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><s:"+method+" xmlns:s=\""+namespace+"\"><"+parameter+">"+value+"</"+parameter+"></s:"+method+"></soap:Body></soap:Envelope>";
  try{var request=HttpRequest.newBuilder(URI.create("https://"+(environment==1?"celcer":"cel")+".sri.gob.ec/comprobantes-electronicos-ws/"+service)).timeout(Duration.ofSeconds(30)).header("Content-Type","text/xml; charset=utf-8").header("SOAPAction","\"\"").POST(HttpRequest.BodyPublishers.ofString(envelope,StandardCharsets.UTF_8)).build();
   var pending=client.sendAsync(request,info->new LimitedBodySubscriber(4_000_000));
   try{
    var response=pending.get(30,java.util.concurrent.TimeUnit.SECONDS);
    if(response.statusCode()!=200||response.body().length>4_000_000)throw new IllegalStateException("SRI response unavailable");
    return parse(new String(response.body(),StandardCharsets.UTF_8));
   }catch(java.util.concurrent.TimeoutException e){pending.cancel(true);throw new IllegalStateException("SRI response timed out");}
   catch(InterruptedException e){pending.cancel(true);throw e;}
  }catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException("SRI request interrupted");}catch(java.util.concurrent.ExecutionException e){throw new IllegalStateException("SRI request unavailable");}
 }
 public static Reply parse(String xml){
  var d=SecureXml.parse(xml);if(d.getElementsByTagNameNS("http://schemas.xmlsoap.org/soap/envelope/","Fault").getLength()>0)throw new IllegalStateException("SRI SOAP fault");
  var states=d.getElementsByTagName("estado");String status="PENDING";
  for(int i=0;i<states.getLength();i++){String candidate=states.item(i).getTextContent().trim();if(candidate.equals("AUTORIZADO")){status=candidate;break;}if(java.util.Set.of("RECIBIDA","DEVUELTA","NO AUTORIZADO","RECHAZADO").contains(candidate))status=candidate;}
  return new Reply(status,xml);
 }
}

