package ec.com.prograwebs.facturacion.sri.infrastructure;
import ec.com.prograwebs.facturacion.sri.domain.RideRenderer;
import org.springframework.stereotype.Component;
import org.w3c.dom.*;
@Component public class HtmlRideRenderer implements RideRenderer {
 public String render(String xml,String authorization,int environment){
  var d=SecureXml.parse(xml);var a=SecureXml.parse(authorization);StringBuilder h=new StringBuilder("<!doctype html><html lang=\"es\"><meta charset=\"utf-8\"><title>Factura electrónica</title><style>body{font:14px sans-serif;margin:32px;color:#111}table{width:100%;border-collapse:collapse}td,th{border:1px solid #888;padding:8px;text-align:left}h1{font-size:24px}.key{overflow-wrap:anywhere} @media print{body{margin:0}}</style><body><h1>FACTURA ELECTRÓNICA</h1>");
  field(h,"Ambiente",environment==1?"PRUEBAS — SIN VALIDEZ TRIBUTARIA":"PRODUCCIÓN");
  field(h,"Razón social",text(d,"razonSocial"));field(h,"Nombre comercial",text(d,"nombreComercial"));field(h,"RUC",text(d,"ruc"));field(h,"Dirección matriz",text(d,"dirMatriz"));field(h,"Dirección establecimiento",text(d,"dirEstablecimiento"));field(h,"Obligado a llevar contabilidad",text(d,"obligadoContabilidad"));
  field(h,"Número",text(d,"estab")+"-"+text(d,"ptoEmi")+"-"+text(d,"secuencial"));field(h,"Fecha emisión",text(d,"fechaEmision"));field(h,"Emisión","NORMAL");field(h,"Autorización",text(a,"numeroAutorizacion"));field(h,"Fecha autorización",text(a,"fechaAutorizacion"));field(h,"Clave de acceso",text(d,"claveAcceso"));
  field(h,"Comprador",text(d,"razonSocialComprador"));field(h,"Identificación",text(d,"identificacionComprador"));field(h,"Dirección comprador",text(d,"direccionComprador"));
  h.append("<table><thead><tr><th>Código</th><th>Descripción</th><th>Cantidad</th><th>Precio unitario</th><th>Descuento</th><th>Subtotal</th></tr></thead><tbody>");var lines=d.getElementsByTagName("detalle");
  for(int i=0;i<lines.getLength();i++){var line=(Element)lines.item(i);h.append("<tr>");for(String name:new String[]{"codigoPrincipal","descripcion","cantidad","precioUnitario","descuento","precioTotalSinImpuesto"})h.append("<td>").append(escape(text(line,name))).append("</td>");h.append("</tr>");}h.append("</tbody></table>");
  field(h,"Subtotal sin impuestos",text(d,"totalSinImpuestos"));field(h,"Descuento total",text(d,"totalDescuento"));var taxes=d.getElementsByTagName("totalImpuesto");for(int i=0;i<taxes.getLength();i++){var tax=(Element)taxes.item(i);field(h,"Impuesto "+text(tax,"codigo")+" / "+text(tax,"codigoPorcentaje"),"Base: "+text(tax,"baseImponible")+"; valor: "+text(tax,"valor"));}
  field(h,"Propina",text(d,"propina"));field(h,"Importe total",text(d,"importeTotal"));field(h,"Moneda",text(d,"moneda"));var payments=d.getElementsByTagName("pago");for(int i=0;i<payments.getLength();i++){var p=(Element)payments.item(i);field(h,"Forma de pago "+text(p,"formaPago"),text(p,"total"));}
  var extra=d.getElementsByTagName("campoAdicional");for(int i=0;i<extra.getLength();i++){var e=(Element)extra.item(i);field(h,e.getAttribute("nombre"),e.getTextContent());}return h.append("</body></html>").toString();
 }
 private static String text(Document d,String tag){var n=d.getElementsByTagName(tag);return n.getLength()==0?"":n.item(0).getTextContent();}
 private static String text(Element e,String tag){var n=e.getElementsByTagName(tag);return n.getLength()==0?"":n.item(0).getTextContent();}
 private static void field(StringBuilder h,String label,String value){h.append("<p class=\"key\"><strong>").append(escape(label)).append(": </strong>").append(escape(value)).append("</p>");}
 private static String escape(String s){return s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&#39;");}
}
