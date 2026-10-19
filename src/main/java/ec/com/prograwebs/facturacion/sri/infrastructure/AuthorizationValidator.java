package ec.com.prograwebs.facturacion.sri.infrastructure;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/** Validates one coherent authorization, never fields collected from different records. */
public final class AuthorizationValidator {
    private AuthorizationValidator() {}
    public record Evidence(String number, OffsetDateTime date) {}

    public static Evidence validate(String response, String key, int environment, String signedXml) {
        var document=SecureXml.parse(response);
        Element selected=record(document,Set.of("AUTORIZADO"));
        if (!key.equals(value(selected,"numeroAutorizacion"))) throw invalid();
        return new Evidence(key,validateDocument(selected,environment,signedXml));
    }

    /** A negative reply must concern this invoice before making the state terminal. */
    public static void validateRejection(String response,String key,int environment,String signedXml) {
        var document=SecureXml.parse(response);
        var consulted=document.getElementsByTagName("claveAccesoConsultada");
        if (consulted.getLength()!=1 || !key.equals(consulted.item(0).getTextContent().trim())) throw invalid();
        validateDocument(record(document,Set.of("NO AUTORIZADO","RECHAZADO")),environment,signedXml);
    }

    private static Element record(org.w3c.dom.Document document,Set<String> states) {
        var records=document.getElementsByTagName("autorizacion");
        Element selected=null;
        for (int i=0;i<records.getLength();i++) {
            var entry=(Element)records.item(i);
            if (states.contains(value(entry,"estado"))) {
                if (selected!=null) throw invalid();
                selected=entry;
            }
        }
        if (selected==null) throw invalid();
        return selected;
    }

    private static OffsetDateTime validateDocument(Element selected,int environment,String signedXml) {
        if (!(environment==1?"PRUEBAS":"PRODUCCION").equals(value(selected,"ambiente"))) throw invalid();
        OffsetDateTime date;
        try { date=OffsetDateTime.parse(value(selected,"fechaAutorizacion")); }
        catch (RuntimeException ex) { throw invalid(); }
        String echoed=value(selected,"comprobante");
        var expected=SecureXml.parse(signedXml).getDocumentElement();
        var actual=SecureXml.parse(echoed).getDocumentElement();
        SecureXml.validateInvoice(echoed);
        // Whitespace between elements participates in XML canonicalization and must remain
        // intact. SOAP CDATA extraction may change the declaration, never signed text nodes.
        if (!equivalent(expected,actual)) throw invalid();
        return date;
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
        for (Node n=e.getFirstChild();n!=null;n=n.getNextSibling()) {
            if (n.getNodeType()==Node.COMMENT_NODE) continue;
            result.add(n);
        }
        return result;
    }
    private static IllegalArgumentException invalid() { return new IllegalArgumentException("Inconsistent SRI authorization"); }
}
