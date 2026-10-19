package ec.com.prograwebs.facturacion;

import ec.com.prograwebs.facturacion.sri.infrastructure.PdfBoxRideRenderer;
import java.nio.file.*;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PdfRideRendererTest {
    private String invoice(int lines) {
        StringBuilder details=new StringBuilder();
        for(int i=1;i<=lines;i++) details.append("<detalle><codigoPrincipal>SKU-").append(i)
            .append("</codigoPrincipal><descripcion>Servicio sintético de revisión técnica número ").append(i)
            .append("</descripcion><cantidad>1</cantidad><precioUnitario>10.00</precioUnitario><descuento>0.00</descuento><precioTotalSinImpuesto>10.00</precioTotalSinImpuesto></detalle>");
        return "<factura><infoTributaria><razonSocial>Emisor sintético de pruebas</razonSocial><ruc>0000000000001</ruc><estab>001</estab><ptoEmi>002</ptoEmi><secuencial>000000001</secuencial><claveAcceso>"+"1".repeat(49)+"</claveAcceso><dirMatriz>Dirección sintética, Quito</dirMatriz></infoTributaria><infoFactura><fechaEmision>19/10/2026</fechaEmision><razonSocialComprador>Comprador de pruebas</razonSocialComprador><identificacionComprador>0000000000</identificacionComprador><totalSinImpuestos>"+(lines*10)+".00</totalSinImpuestos><importeTotal>"+(lines*10)+".00</importeTotal><moneda>DOLAR</moneda></infoFactura><detalles>"+details+"</detalles></factura>";
    }
    @Test void paginatedPdfRetainsEveryDetailAndMarksEveryPageAsTest()throws Exception {
        byte[] bytes=new PdfBoxRideRenderer().render(invoice(80),"<autorizacion><numeroAutorizacion>"+"1".repeat(49)+"</numeroAutorizacion><fechaAutorizacion>2026-10-19T12:00:00-05:00</fechaAutorizacion></autorizacion>",1);
        try(var pdf=Loader.loadPDF(bytes)) {
            assertTrue(pdf.getNumberOfPages()>1);
            var stripper=new PDFTextStripper();String content=stripper.getText(pdf);
            for(int i=1;i<=80;i++)assertTrue(content.contains("SKU-"+i+":"));
            assertTrue(content.contains("800.00 DOLAR"));assertTrue(content.contains("revisión técnica"));
            for(int i=1;i<=pdf.getNumberOfPages();i++) {
                stripper.setStartPage(i);stripper.setEndPage(i);
                assertTrue(stripper.getText(pdf).contains("PRUEBAS - SIN VALIDEZ TRIBUTARIA"));
                assertTrue(stripper.getText(pdf).contains("Página "+i));
            }
            var destination=Path.of("target","ride-preview");Files.createDirectories(destination);
            Files.write(destination.resolve("synthetic-ride.pdf"),bytes);
            var renderer=new PDFRenderer(pdf);
            for(int i=0;i<pdf.getNumberOfPages();i++) ImageIO.write(renderer.renderImageWithDPI(i,100),"png",destination.resolve("page-"+(i+1)+".png").toFile());
        }
    }
    @Test void productionIsNeverRenderedAsCertification() {
        assertThrows(IllegalArgumentException.class,()->new PdfBoxRideRenderer().render(invoice(1),"<autorizacion/>",2));
    }
}
