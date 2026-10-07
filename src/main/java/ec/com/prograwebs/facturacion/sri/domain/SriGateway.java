package ec.com.prograwebs.facturacion.sri.domain;
public interface SriGateway {
 record Reply(String status,String xml){}
 Reply receive(int environment,String signedXml);
 Reply authorize(int environment,String accessKey);
}
