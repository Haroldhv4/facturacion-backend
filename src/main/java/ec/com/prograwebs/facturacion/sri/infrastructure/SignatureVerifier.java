package ec.com.prograwebs.facturacion.sri.infrastructure;

import java.security.PublicKey;
import java.util.HashSet;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.Transform;
import javax.xml.crypto.dsig.dom.DOMValidateContext;
import org.w3c.dom.Element;

/** Offline verification pinned to the supplied certificate; does not establish CA trust. */
public final class SignatureVerifier {
    private SignatureVerifier() {}
    public static void verify(String xml, PublicKey expectedKey) {
        try {
            var document=SecureXml.parse(xml);
            var root=document.getDocumentElement();
            if (!"factura".equals(root.getTagName()) || !"comprobante".equals(root.getAttribute("id"))) throw new IllegalArgumentException();
            var signatures=document.getElementsByTagNameNS(XMLSignature.XMLNS,"Signature");
            if (signatures.getLength()!=1 || signatures.item(0).getParentNode()!=root) throw new IllegalArgumentException();
            var ids=new HashSet<String>();
            var elements=document.getElementsByTagName("*");
            for (int i=0;i<elements.getLength();i++) {
                var element=(Element)elements.item(i);
                for (String attribute:new String[]{"id","Id"}) if (element.hasAttribute(attribute)) {
                    if (!ids.add(element.getAttribute(attribute))) throw new IllegalArgumentException();
                    element.setIdAttribute(attribute,true);
                }
            }
            var context=new DOMValidateContext(expectedKey,signatures.item(0));
            // Narrow SRI interoperability exception. External dereferences remain forbidden.
            context.setProperty("org.jcp.xml.dsig.secureValidation",false);
            var factory=XMLSignatureFactory.getInstance("DOM");
            var dereferencer=factory.getURIDereferencer();
            context.setURIDereferencer((reference,ctx)->{
                if (reference.getURI()==null || !reference.getURI().startsWith("#") || !ids.contains(reference.getURI().substring(1)))
                    throw new javax.xml.crypto.URIReferenceException("Only unique local signature references allowed");
                return dereferencer.dereference(reference,ctx);
            });
            var signature=factory.unmarshalXMLSignature(context);
            var references=signature.getSignedInfo().getReferences();
            if (!SignatureMethod.RSA_SHA1.equals(signature.getSignedInfo().getSignatureMethod().getAlgorithm())
                    || !CanonicalizationMethod.INCLUSIVE.equals(signature.getSignedInfo().getCanonicalizationMethod().getAlgorithm()))
                throw new IllegalArgumentException();
            var targets=new HashSet<String>();
            for (var reference:references) {
                if (!targets.add(reference.getURI()) || !DigestMethod.SHA1.equals(reference.getDigestMethod().getAlgorithm()))
                    throw new IllegalArgumentException();
                // Disabling secureValidation for legacy SHA1 must not enable arbitrary XSLT/XPath.
                var transforms=reference.getTransforms();
                if ("#comprobante".equals(reference.getURI())) {
                    if (transforms.size()!=1 || !Transform.ENVELOPED.equals(transforms.getFirst().getAlgorithm()))
                        throw new IllegalArgumentException();
                } else if (!transforms.isEmpty()) throw new IllegalArgumentException();
            }
            if (references.size()!=3 || references.stream().noneMatch(r->"#comprobante".equals(r.getURI()))
                    || !signature.validate(context)) throw new IllegalArgumentException();
        } catch (Exception ex) { throw new IllegalArgumentException("Signed invoice verification failed"); }
    }
}
