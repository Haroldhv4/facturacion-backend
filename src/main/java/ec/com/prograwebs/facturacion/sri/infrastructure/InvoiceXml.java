package ec.com.prograwebs.facturacion.sri.infrastructure;

import ec.com.prograwebs.facturacion.sri.domain.Issuer;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.*;
import org.w3c.dom.Element;
import org.springframework.stereotype.Component;

/** Domestic invoice 2.1.0. Special tax regimes require a dedicated extension. */
@Component public class InvoiceXml {
 public String generate(Document sale,Issuer issuer,int environment,long sequence,String key,String paymentCode){
  if(sale.kind()!=Kind.SALE||!sale.status().equals("CONFIRMED"))throw new IllegalArgumentException("Confirmed sale required");
  if(issuer.providerRuc()==null||!issuer.providerRuc().matches("[0-9]{13}"))throw new IllegalArgumentException("Provider RUC required");
  var d=SecureXml.parse("<factura id=\"comprobante\" version=\"2.1.0\"/>");var root=d.getDocumentElement();
  var header=child(root,"infoTributaria",null);
  child(header,"ambiente",environment);child(header,"tipoEmision","1");child(header,"razonSocial",issuer.legalName());
  if(issuer.tradeName()!=null&&!issuer.tradeName().isBlank())child(header,"nombreComercial",issuer.tradeName());
  child(header,"ruc",issuer.ruc());child(header,"claveAcceso",key);child(header,"codDoc","01");child(header,"estab",issuer.establishment());child(header,"ptoEmi",issuer.emissionPoint());child(header,"secuencial",String.format(Locale.ROOT,"%09d",sequence));child(header,"dirMatriz",issuer.matrixAddress());
  var info=child(root,"infoFactura",null);child(info,"fechaEmision",sale.documentDate().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));child(info,"dirEstablecimiento",issuer.branchAddress());child(info,"obligadoContabilidad",issuer.accountingRequired()?"SI":"NO");
  String type=switch(sale.party().identificationType()){case "RUC"->"04";case "CEDULA"->"05";case "PASSPORT"->"06";default->throw new IllegalArgumentException("Unsupported buyer identification for domestic invoice");};
  child(info,"tipoIdentificacionComprador",type);child(info,"razonSocialComprador",sale.party().legalName());child(info,"identificacionComprador",sale.party().identification());
  if(sale.party().address()!=null&&!sale.party().address().isBlank())child(info,"direccionComprador",sale.party().address());
  child(info,"totalSinImpuestos",sale.net());child(info,"totalDescuento",sale.lines().stream().map(Line::discount).reduce(BigDecimal.ZERO,BigDecimal::add).setScale(2));
  Map<String,TaxAmount> totals=new TreeMap<>();
  for(var line:sale.lines()){
   if(line.taxes().size()!=1)throw new IllegalArgumentException("Each domestic line requires exactly one IVA classification, including zero rate");
   for(var tax:line.taxes()){
    if(!tax.code().equals("2"))throw new IllegalArgumentException("Only domestic IVA supported by this generator");
    var previous=totals.get(tax.code()+":"+tax.percentageCode());
    if(previous!=null&&previous.rate().compareTo(tax.rate())!=0)throw new IllegalArgumentException("Conflicting rates for the same SRI classification");
    totals.merge(tax.code()+":"+tax.percentageCode(),tax,(a,b)->new TaxAmount(a.code(),a.percentageCode(),a.rate(),a.base().add(b.base()),a.amount().add(b.amount())));
   }
  }
  var taxTotals=child(info,"totalConImpuestos",null);
  for(var t:totals.values()){var n=child(taxTotals,"totalImpuesto",null);child(n,"codigo",t.code());child(n,"codigoPorcentaje",t.percentageCode());child(n,"baseImponible",t.base());child(n,"valor",t.amount());}
  child(info,"propina","0.00");child(info,"importeTotal",sale.total());child(info,"moneda","DOLAR");var pay=child(child(info,"pagos",null),"pago",null);child(pay,"formaPago",paymentCode);child(pay,"total",sale.total());
  var lines=child(root,"detalles",null);
  for(var l:sale.lines()){var n=child(lines,"detalle",null);child(n,"codigoPrincipal",l.sku());child(n,"descripcion",l.description());child(n,"cantidad",l.quantity());child(n,"precioUnitario",l.unitPrice());child(n,"descuento",l.discount());child(n,"precioTotalSinImpuesto",l.net());var taxes=child(n,"impuestos",null);for(var t:l.taxes()){var tax=child(taxes,"impuesto",null);child(tax,"codigo",t.code());child(tax,"codigoPorcentaje",t.percentageCode());child(tax,"tarifa",t.rate());child(tax,"baseImponible",t.base());child(tax,"valor",t.amount());}}
  var additional=child(child(root,"infoAdicional",null),"campoAdicional",issuer.providerRuc());additional.setAttribute("nombre","RUC Proveedor");
  String xml=SecureXml.serialize(d);SecureXml.validateInvoice(xml);return xml;
 }
 private static Element child(Element parent,String name,Object value){var e=parent.getOwnerDocument().createElement(name);if(value!=null)e.setTextContent(value instanceof BigDecimal b?b.toPlainString():value.toString());parent.appendChild(e);return e;}
}
