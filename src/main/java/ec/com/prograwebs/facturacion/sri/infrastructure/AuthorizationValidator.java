package ec.com.prograwebs.facturacion.sri.infrastructure;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Validates one coherent authorization, never fields collected from different records. */
public final class AuthorizationValidator {
    private AuthorizationValidator() {}
    public record Evidence(String number, OffsetDateTime date) {}

    public static Evidence validate(String response, String key, int environment, String signedXml) {
        var document=SecureXml.parse(response);
        var records=document.getElementsByTagName("autorizacion");
        Element selected=null;
        for (int i=0;i<records.getLength();i++) {
            var entry=(Element)records.item(i);
            if ("AUTORIZADO".equals(value(entry,"estado"))) {
                if (selected!=null) throw invalid();
                selected=entry;
            }
        }
        if (selected==null || !key.equals(value(selected,"numeroAutorizacion"))
                || !(environment==1?"PRUEBAS":"PRODUCCION").equals(value(selected,"ambiente"))) throw invalid();
        OffsetDateTime date;
        try { date=OffsetDateTime.parse(value(selected,"fechaAutorizacion")); }
        catch (RuntimeException ex) { throw invalid(); }
        String echoed=value(selected,"comprobante");
        var expected=SecureXml.parse(signedXml).getDocumentElement();
        var actual=SecureXml.parse(echoed).getDocumentElement();
        SecureXml.validateInvoice(echoed);
        // Preserve all signed content, attributes and signature. Only XML declaration and
        // formatting between elements may differ after SOAP CDATA serialization.
        if (!equivalent(expected,actual)) throw invalid();
        return new Evidence(key,date);
    }

    private static String value(Element parent,String name) {
        Element result=null;
        for (Node n=parent.getFirstChild();n!=null;n=n.getNextSibling())
            if (n instanceof Element e && name.equals(e.getTagName())) {
                if (result!=null) throw invalid();
                result=e;
            }
        if (result==null) throw invalid();
        return result.getTextContent().trim();
    }

    private static boolean equivalent(Element a,Element b) {
        if (!a.getTagName().equals(b.getTagName()) || a.getAttributes().getLength()!=b.getAttributes().getLength()) return false;
        for (int i=0;i<a.getAttributes().getLength();i++) {
            Node attribute=a.getAttributes().item(i);
            if (!b.hasAttribute(attribute.getNodeName()) || !attribute.getNodeValue().equals(b.getAttribute(attribute.getNodeName()))) return false;
        }
        List<Node> left=content(a),right=content(b);
        if (left.size()!=right.size()) return false;
        for (int i=0;i<left.size();i++) {
            Node l=left.get(i),r=right.get(i);
            if (l instanceof Element le) { if (!(r instanceof Element re) || !equivalent(le,re)) return false; }
            else if (r instanceof Element || !l.getTextContent().equals(r.getTextContent())) return false;
        }
        return true;
    }
    private static List<Node> content(Element e) {
        var result=new ArrayList<Node>();
        boolean elements=false;
        for (Node n=e.getFirstChild();n!=null;n=n.getNextSibling()) if (n instanceof Element) elements=true;
        for (Node n=e.getFirstChild();n!=null;n=n.getNextSibling()) {
            if (n.getNodeType()==Node.COMMENT_NODE || n.getNodeType()==Node.PROCESSING_INSTRUCTION_NODE) continue;
            if (elements && !(n instanceof Element) && n.getTextContent().isBlank()) continue;
            result.add(n);
        }
        return result;
    }
    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Inconsistent SRI authorization"); }
}
