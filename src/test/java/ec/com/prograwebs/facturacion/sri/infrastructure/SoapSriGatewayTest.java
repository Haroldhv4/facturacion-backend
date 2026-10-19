package ec.com.prograwebs.facturacion.sri.infrastructure;
import org.junit.jupiter.api.Test;import org.mockito.ArgumentCaptor;
import java.net.http.*;import java.io.*;import java.nio.*;import java.nio.charset.StandardCharsets;
import java.util.*;import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;import static org.mockito.Mockito.*;
class SoapSriGatewayTest {
 @Test @SuppressWarnings("unchecked") void totalResponseTimeoutCancelsPendingRequest()throws Exception{
  var client=mock(HttpClient.class);
  var pending=(CompletableFuture<HttpResponse<byte[]>>)mock(CompletableFuture.class);
  when(pending.get(30,TimeUnit.SECONDS)).thenThrow(new TimeoutException());
  doReturn(pending).when(client).sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());
  var failure=assertThrows(IllegalStateException.class,()->new SoapSriGateway(true,false,client).authorize(1,"1".repeat(49)));
  assertEquals("SRI response timed out",failure.getMessage());
  verify(pending).cancel(true);
 }
 @SuppressWarnings("unchecked")
 HttpResponse<byte[]> response(String body,int status){var r=(HttpResponse<byte[]>)mock(HttpResponse.class);when(r.statusCode()).thenReturn(status);when(r.body()).thenReturn(body.getBytes(StandardCharsets.UTF_8));return r;}
 String body(HttpRequest request)throws Exception{var result=new CompletableFuture<String>();var bytes=new ByteArrayOutputStream();request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>(){public void onSubscribe(Flow.Subscription s){s.request(Long.MAX_VALUE);}public void onNext(ByteBuffer b){byte[] next=new byte[b.remaining()];b.get(next);bytes.writeBytes(next);}public void onError(Throwable t){result.completeExceptionally(t);}public void onComplete(){result.complete(bytes.toString(StandardCharsets.UTF_8));}});return result.get(5,TimeUnit.SECONDS);}
 @Test void receptionUsesOfficialTestEndpointAndBase64SoapBody()throws Exception{
  var client=mock(HttpClient.class);doReturn(CompletableFuture.completedFuture(response("<RespuestaRecepcionComprobante><estado>RECIBIDA</estado></RespuestaRecepcionComprobante>",200))).when(client).sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());
  String xml="<factura>é &amp; test</factura>";assertEquals("RECIBIDA",new SoapSriGateway(true,false,client).receive(1,xml).status());
  var request=ArgumentCaptor.forClass(HttpRequest.class);verify(client).sendAsync(request.capture(),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());
  assertEquals("https://celcer.sri.gob.ec/comprobantes-electronicos-ws/RecepcionComprobantesOffline",request.getValue().uri().toString());
  var envelope=SecureXml.parse(body(request.getValue()));assertEquals(xml,new String(Base64.getDecoder().decode(envelope.getElementsByTagName("xml").item(0).getTextContent()),StandardCharsets.UTF_8));assertTrue(request.getValue().timeout().isPresent());
 }
 @Test void productionIsBlockedEvenWithAccidentalEnableFlag() {
  var client=mock(HttpClient.class);
  var gateway=new SoapSriGateway(true,true,client);
  assertThrows(IllegalStateException.class,()->gateway.authorize(2,"1".repeat(49)));
  assertThrows(IllegalStateException.class,()->gateway.receive(2,"<test/>"));
  verifyNoInteractions(client);
 }
 @Test void transportFailureAndOversizeResponseAreRetryable()throws Exception{
  var client=mock(HttpClient.class);when(client.sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any())).thenReturn(CompletableFuture.failedFuture(new IOException("synthetic timeout")));
  assertThrows(IllegalStateException.class,()->new SoapSriGateway(true,false,client).receive(1,"<test/>"));
  doReturn(CompletableFuture.completedFuture(response("x".repeat(4_000_001),200))).when(client).sendAsync(any(HttpRequest.class),org.mockito.ArgumentMatchers.<HttpResponse.BodyHandler<byte[]>>any());assertThrows(IllegalStateException.class,()->new SoapSriGateway(true,false,client).receive(1,"<test/>"));
 }
}

