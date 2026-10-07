package ec.com.prograwebs.facturacion.sri.infrastructure;

import java.io.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.*;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.*;
import javax.xml.validation.SchemaFactory;
import org.w3c.dom.Document;

public final class SecureXml {
 private SecureXml(){}
 public static Document parse(String xml){
  if(xml==null||xml.length()>4_000_000)throw new IllegalArgumentException("Invalid XML size");
  try{var f=DocumentBuilderFactory.newInstance();f.setNamespaceAware(true);f.setFeature("http://apache.org/xml/features/disallow-doctype-decl",true);f.setFeature("http://xml.org/sax/features/external-general-entities",false);f.setFeature("http://xml.org/sax/features/external-parameter-entities",false);f.setXIncludeAware(false);f.setExpandEntityReferences(false);f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");return f.newDocumentBuilder().parse(new org.xml.sax.InputSource(new StringReader(xml)));}catch(Exception e){throw new IllegalArgumentException("Invalid XML",e);}
 }
 public static String serialize(Document d){
  try{var f=TransformerFactory.newInstance();f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD,"");f.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET,"");var t=f.newTransformer();t.setOutputProperty(OutputKeys.ENCODING,"UTF-8");t.setOutputProperty(OutputKeys.INDENT,"no");var w=new StringWriter();t.transform(new DOMSource(d),new StreamResult(w));return w.toString();}catch(Exception e){throw new IllegalStateException("Cannot serialize XML",e);}
 }
 public static void validateInvoice(String xml){
  try(var schema=SecureXml.class.getResourceAsStream("/sri/factura_V2.1.0.xsd");var signature=SecureXml.class.getResourceAsStream("/sri/xmldsig-core-schema.xsd")){
   var f=SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI);f.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD,"");f.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");var validator=f.newSchema(new Source[]{new StreamSource(signature),new StreamSource(schema)}).newValidator();validator.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD,"");validator.setProperty(XMLConstants.ACCESS_EXTERNAL_SCHEMA,"");validator.validate(new DOMSource(parse(xml)));
  }catch(Exception e){throw new IllegalArgumentException("Invoice does not match SRI XSD 2.1.0",e);}
 }
}
