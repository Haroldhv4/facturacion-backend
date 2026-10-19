package ec.com.prograwebs.facturacion.sri.domain;

public interface PdfRideRenderer {
    byte[] render(String generatedXml, String authorizationXml, int environment);
}
