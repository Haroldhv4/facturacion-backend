package ec.com.prograwebs.facturacion.sri.infrastructure;

import ec.com.prograwebs.facturacion.sri.domain.PdfRideRenderer;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.springframework.stereotype.Component;
import org.w3c.dom.Element;

/** Local rendering only: no browser, remote resources, JavaScript or external fonts. */
@Component
public class PdfBoxRideRenderer implements PdfRideRenderer {
    @Override public byte[] render(String xml, String authorization, int environment) {
        if (environment!=1) throw new IllegalArgumentException("Only certification RIDE supported");
        var invoice=SecureXml.parse(xml).getDocumentElement();
        var evidence=SecureXml.parse(authorization).getDocumentElement();
        try (var pdf=new PDDocument(); var output=new ByteArrayOutputStream()) {
            var fontStream=PdfBoxRideRenderer.class.getResourceAsStream("/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf");
            if (fontStream==null) throw new IOException("Embedded font unavailable");
            PDType0Font font;
            try (fontStream) { font=PDType0Font.load(pdf,fontStream); }
            pdf.getDocumentInformation().setTitle("RIDE - Factura electrónica de pruebas");
            try (var layout=new Layout(pdf,font,text(invoice,"estab")+"-"+text(invoice,"ptoEmi")+"-"+text(invoice,"secuencial"))) {
                layout.section("Emisor");
                for (String[] field:new String[][]{{"Razón social","razonSocial"},{"Nombre comercial","nombreComercial"},{"RUC","ruc"},{"Dirección matriz","dirMatriz"},{"Dirección establecimiento","dirEstablecimiento"},{"Obligado a llevar contabilidad","obligadoContabilidad"}})
                    layout.field(field[0],text(invoice,field[1]));
                layout.section("Autorización y emisión");
                layout.field("Número de autorización",text(evidence,"numeroAutorizacion"));
                layout.field("Fecha autorización",text(evidence,"fechaAutorizacion"));
                layout.field("Clave de acceso",text(invoice,"claveAcceso"));
                layout.field("Fecha emisión",text(invoice,"fechaEmision"));
                layout.field("Tipo de emisión","NORMAL");
                layout.section("Comprador");
                layout.field("Razón social",text(invoice,"razonSocialComprador"));
                layout.field("Identificación",text(invoice,"identificacionComprador"));
                layout.field("Dirección",text(invoice,"direccionComprador"));
                layout.section("Detalle");
                var details=invoice.getElementsByTagName("detalle");
                for (int i=0;i<details.getLength();i++) {
                    var line=(Element)details.item(i);
                    layout.detail((i+1)+". "+text(line,"codigoPrincipal"),text(line,"descripcion"),
                            text(line,"cantidad")+" / "+text(line,"precioUnitario")+" / "+text(line,"descuento")+" / "+text(line,"precioTotalSinImpuesto"));
                }
                layout.section("Totales");
                layout.field("Subtotal sin impuestos",text(invoice,"totalSinImpuestos"));
                layout.field("Descuento total",text(invoice,"totalDescuento"));
                var taxes=invoice.getElementsByTagName("totalImpuesto");
                for (int i=0;i<taxes.getLength();i++) {
                    var tax=(Element)taxes.item(i);
                    layout.field("Impuesto "+text(tax,"codigo")+" / "+text(tax,"codigoPorcentaje"),"Base: "+text(tax,"baseImponible")+"; valor: "+text(tax,"valor"));
                }
                layout.field("Propina",text(invoice,"propina"));
                layout.field("IMPORTE TOTAL",text(invoice,"importeTotal")+" "+text(invoice,"moneda"));
                layout.section("Pagos e información adicional");
                var payments=invoice.getElementsByTagName("pago");
                for (int i=0;i<payments.getLength();i++) {
                    var payment=(Element)payments.item(i);
                    layout.field("Forma de pago "+text(payment,"formaPago"),text(payment,"total"));
                }
                var extra=invoice.getElementsByTagName("campoAdicional");
                for (int i=0;i<extra.getLength();i++) {
                    var field=(Element)extra.item(i);
                    layout.field(field.getAttribute("nombre"),field.getTextContent());
                }
            }
            pdf.save(output);
            return output.toByteArray();
        } catch (IOException | IllegalArgumentException ex) {
            throw new IllegalStateException("Cannot render invoice PDF");
        }
    }

    private static String text(Element parent,String tag) {
        var nodes=parent.getElementsByTagName(tag);
        return nodes.getLength()==0?"":nodes.item(0).getTextContent();
    }

    private static final class Layout implements AutoCloseable {
        private static final float MARGIN=42, WIDTH=511, LINE=14;
        private final PDDocument pdf;
        private final PDType0Font font;
        private final String number;
        private PDPageContentStream stream;
        private float y;
        Layout(PDDocument pdf,PDType0Font font,String number)throws IOException {
            this.pdf=pdf;this.font=font;this.number=number;page();
        }
        private void page()throws IOException {
            if (stream!=null) stream.close();
            var page=new PDPage(PDRectangle.A4);pdf.addPage(page);
            stream=new PDPageContentStream(pdf,page);
            y=792;write("FACTURA ELECTRÓNICA",17);y-=24;
            write("PRUEBAS - SIN VALIDEZ TRIBUTARIA",11);y-=19;
            write("No. "+number,11);y-=27;
            stream.beginText();stream.setFont(font,9);stream.newLineAtOffset(MARGIN,24);
            stream.showText("RIDE de certificación | Página "+pdf.getNumberOfPages());stream.endText();
        }
        private void ensure(float space)throws IOException { if (y-space<48) page(); }
        void section(String title)throws IOException {
            ensure(48);y-=6;write(title,12);y-=19;
        }
        void field(String label,String value)throws IOException {
            if (value.isBlank()) return;
            for (String line:wrap(label+": "+value)) { ensure(LINE);write(line,10);y-=LINE; }
            y-=3;
        }
        void detail(String label,String description,String values)throws IOException {
            String amounts="Cantidad / precio unitario / descuento / subtotal";
            ensure((wrap(label+": "+description).size()+wrap(amounts+": "+values).size())*LINE+6);
            field(label,description);field(amounts,values);
        }
        private List<String> wrap(String value)throws IOException {
            var lines=new ArrayList<String>();var line=new StringBuilder();
            // Split long keys and unbroken descriptions too; never clip signed values.
            for (int cp:value.replaceAll("\\s+"," ").codePoints().toArray()) {
                String character=new String(Character.toChars(cp));
                if (font.getStringWidth(line+character)/1000*10>WIDTH && !line.isEmpty()) {
                    lines.add(line.toString());line.setLength(0);
                }
                line.append(character);
            }
            if (!line.isEmpty()) lines.add(line.toString());
            return lines;
        }
        private void write(String value,float size)throws IOException {
            stream.beginText();stream.setFont(font,size);stream.newLineAtOffset(MARGIN,y);
            stream.showText(value);stream.endText();
        }
        @Override public void close()throws IOException { if(stream!=null)stream.close(); }
    }
}
