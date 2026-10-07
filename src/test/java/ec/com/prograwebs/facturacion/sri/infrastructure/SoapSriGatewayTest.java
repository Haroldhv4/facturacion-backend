package ec.com.prograwebs.facturacion.sri.infrastructure;
import org.junit.jupiter.api.Test;import org.mockito.ArgumentCaptor;
import java.net.http.*;import java.io.*;import java.nio.*;import java.nio.charset.StandardCharsets;
import java.util.*;import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class SoapSriGatewayTest {
 @SuppressWarnings("unchecked")
 HttpResponse<InputStream> response(String body,int status){var r=(HttpResponse<InputStream>)mock(HttpResponse.class);when(r.statusCode()).thenReturn(status);when(r.body()).thenReturn(new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8)));return r;}
 String body(HttpRequest request)throws Exception{var result=new CompletableFuture<String>();var bytes=new ByteArrayOutputStream();request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>(){public void onSubscribe(Flow.Subscription s){s.request(Long.MAX_VALUE);}public void onNext(ByteBuffer b){byte[] next=new byte[b.remaining()];b.get(next);bytes.writeBytes(next);}public void onError(Throwable t){result.completeExceptionally(t);}public void onComplete(){result.complete(bytes.toString(StandardCharsets.UTF_8));}});return result.get(5,TimeUnit.SECONDS);}
 @Test void receptionUsesOfficialTestEndpointAndBase64SoapBody()throws Exception{
  var client=mock(HttpClient.class);doReturn(response("<RespuestaRecepcionComprobante><estado>RECIBIDA</estado></RespuestaRecepcionComprobante>",200)).when(client).send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<InputStream>>any());
  String xml="<factura>é &amp; test</factura>";assertEquals("RECIBIDA",new SoapSriGateway(true,false,client).receive(1,xml).status());
  var request=ArgumentCaptor.forClass(HttpRequest.class);verify(client).send(request.capture(),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<InputStream>>any());
  assertEquals("https://celcer.sri.gob.ec/comprobantes-electronicos-ws/RecepcionComprobantesOffline",request.getValue().uri().toString());
  var envelope=SecureXml.parse(body(request.getValue()));assertEquals(xml,new String(Base64.getDecoder().decode(envelope.getElementsByTagName("xml").item(0).getTextContent()),StandardCharsets.UTF_8));assertTrue(request.getValue().timeout().isPresent());
 }
 @Test void authorizationUsesProductionOnlyWhenExplicitlyEnabled()throws Exception{
  var client=mock(HttpClient.class);doReturn(response("<RespuestaAutorizacionComprobante><numeroComprobantes>0</numeroComprobantes></RespuestaAutorizacionComprobante>",200)).when(client).send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<InputStream>>any());
  String key="1".repeat(49);assertEquals("PENDING",new SoapSriGateway(true,true,client).authorize(2,key).status());
  var request=ArgumentCaptor.forClass(HttpRequest.class);verify(client).send(request.capture(),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<InputStream>>any());assertEquals("cel.sri.gob.ec",request.getValue().uri().getHost());assertTrue(body(request.getValue()).contains("<claveAccesoComprobante>"+key));
 }
 @Test void transportFailureAndOversizeResponseAreRetryable()throws Exception{
  var client=mock(HttpClient.class);when(client.send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<InputStream>>any())).thenThrow(new IOException("synthetic timeout"));
  assertThrows(IllegalStateException.class,()->new SoapSriGateway(true,false,client).receive(1,"<test/>"));
  doReturn(response("x".repeat(4_000_001),200)).when(client).send(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<InputStream>>any());assertThrows(IllegalStateException.class,()->new SoapSriGateway(true,false,client).receive(1,"<test/>"));
 }
}

