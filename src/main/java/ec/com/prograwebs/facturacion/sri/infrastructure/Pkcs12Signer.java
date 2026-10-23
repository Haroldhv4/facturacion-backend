package ec.com.prograwebs.facturacion.sri.infrastructure;

import ec.com.prograwebs.facturacion.sri.domain.XmlSigner;
import ec.com.prograwebs.facturacion.sri.domain.CertificateValidationException;
import ec.com.prograwebs.facturacion.sri.domain.CertificateValidationException.Phase;
import java.io.ByteArrayInputStream;
import java.security.*;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPublicKey;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;
import javax.xml.crypto.dom.DOMStructure;
import javax.xml.crypto.dsig.*;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.spec.*;
import org.w3c.dom.*;
import org.springframework.stereotype.Component;

/** Legacy SHA1 is required by SRI ficha 2.34 section 6.8; never used for application secrets. */
@Component public class Pkcs12Signer implements XmlSigner {
 private static final String XADES="http://uri.etsi.org/01903/v1.3.2#";
 @Override public String sign(String xml,byte[] pkcs12,char[] password){
  Phase phase=Phase.PKCS12_OPEN;
  try{
   KeyStore store=KeyStore.getInstance("PKCS12");store.load(new ByteArrayInputStream(pkcs12),password);
   phase=Phase.SIGNING_KEY;
   var aliases=Collections.list(store.aliases()).stream().filter(a->{try{return store.isKeyEntry(a);}catch(Exception e){return false;}}).toList();
   if(aliases.size()!=1)throw new IllegalArgumentException("Exactly one signing key required");
   String alias=aliases.getFirst();var cert=(X509Certificate)store.getCertificate(alias);
   phase=Phase.CERTIFICATE_VALIDITY;
   cert.checkValidity();
   phase=Phase.CERTIFICATE_CHAIN;
   var chain=store.getCertificateChain(alias);
   if(chain==null||chain.length==0)throw new IllegalArgumentException("Signing certificate chain required");
   for(int i=0;i<chain.length;i++){
    var current=(X509Certificate)chain[i];current.checkValidity();
    if(i+1<chain.length){var parent=(X509Certificate)chain[i+1];if(!current.getIssuerX500Principal().equals(parent.getSubjectX500Principal()))throw new IllegalArgumentException("Invalid certificate chain");current.verify(parent.getPublicKey());}
   }
   phase=Phase.KEY_ALGORITHM;
   if(!(cert.getPublicKey() instanceof RSAPublicKey rsa)||rsa.getModulus().bitLength()<2048)throw new IllegalArgumentException("RSA 2048 or stronger required");
   boolean[] usage=cert.getKeyUsage();if(usage!=null&&!usage[0]&&!usage[1])throw new IllegalArgumentException("Certificate cannot sign");
   phase=Phase.SIGNING_KEY;
   var privateKey=(PrivateKey)store.getKey(alias,password);
   phase=Phase.XML_SIGNATURE;
   var d=SecureXml.parse(xml);var root=d.getDocumentElement();
   if(!root.getAttribute("id").equals("comprobante")||d.getElementsByTagNameNS(XMLSignature.XMLNS,"Signature").getLength()!=0)throw new IllegalArgumentException("Unsigned comprobante required");
   root.setIdAttribute("id",true);
   var f=XMLSignatureFactory.getInstance("DOM");String suffix=UUID.randomUUID().toString();String signatureId="Signature-"+suffix,propertiesId="Properties-"+suffix,keyId="Certificate-"+suffix,referenceId="Document-"+suffix;
   var qualifying=d.createElementNS(XADES,"etsi:QualifyingProperties");qualifying.setAttributeNS("http://www.w3.org/2000/xmlns/","xmlns:etsi",XADES);qualifying.setAttribute("Target","#"+signatureId);
   var properties=element(qualifying,XADES,"etsi:SignedProperties",null);properties.setAttribute("Id",propertiesId);properties.setIdAttribute("Id",true);
   var signed=element(properties,XADES,"etsi:SignedSignatureProperties",null);element(signed,XADES,"etsi:SigningTime",OffsetDateTime.now(ZoneOffset.UTC).toString());
   var certificate=element(element(signed,XADES,"etsi:SigningCertificate",null),XADES,"etsi:Cert",null);var digest=element(certificate,XADES,"etsi:CertDigest",null);
   element(digest,XMLSignature.XMLNS,"ds:DigestMethod",null).setAttribute("Algorithm",DigestMethod.SHA1);
   element(digest,XMLSignature.XMLNS,"ds:DigestValue",Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest(cert.getEncoded())));
   var issuer=element(certificate,XADES,"etsi:IssuerSerial",null);element(issuer,XMLSignature.XMLNS,"ds:X509IssuerName",cert.getIssuerX500Principal().getName());element(issuer,XMLSignature.XMLNS,"ds:X509SerialNumber",cert.getSerialNumber().toString());
   var format=element(element(properties,XADES,"etsi:SignedDataObjectProperties",null),XADES,"etsi:DataObjectFormat",null);format.setAttribute("ObjectReference","#"+referenceId);element(format,XADES,"etsi:Description","contenido comprobante");element(format,XADES,"etsi:MimeType","text/xml");
   var digestMethod=f.newDigestMethod(DigestMethod.SHA1,null);
   var refs=List.of(f.newReference("#"+propertiesId,digestMethod,null,"http://uri.etsi.org/01903#SignedProperties",null),f.newReference("#"+keyId,digestMethod),f.newReference("#comprobante",digestMethod,List.of(f.newTransform(Transform.ENVELOPED,(TransformParameterSpec)null)),null,referenceId));
   var info=f.newSignedInfo(f.newCanonicalizationMethod(CanonicalizationMethod.INCLUSIVE,(C14NMethodParameterSpec)null),f.newSignatureMethod(SignatureMethod.RSA_SHA1,null),refs);
   // Build unwrapped base64 BEFORE digesting KeyInfo. Some independent XMLDSig
   // verifiers normalize the CR entities emitted by the JDK's default KeyInfo marshaller.
   var x509Data=d.createElementNS(XMLSignature.XMLNS,"ds:X509Data");
   element(x509Data,XMLSignature.XMLNS,"ds:X509Certificate",Base64.getEncoder().encodeToString(cert.getEncoded()));
   var keyValue=d.createElementNS(XMLSignature.XMLNS,"ds:KeyValue");
   var rsaValue=element(keyValue,XMLSignature.XMLNS,"ds:RSAKeyValue",null);
   element(rsaValue,XMLSignature.XMLNS,"ds:Modulus",unsignedBase64(rsa.getModulus()));
   element(rsaValue,XMLSignature.XMLNS,"ds:Exponent",unsignedBase64(rsa.getPublicExponent()));
   var k=f.getKeyInfoFactory();var keyInfo=k.newKeyInfo(List.of(new DOMStructure(x509Data),new DOMStructure(keyValue)),keyId);
   var signature=f.newXMLSignature(info,keyInfo,List.of(f.newXMLObject(List.of(new DOMStructure(qualifying)),null,null,null)),signatureId,null);
   var context=new DOMSignContext(privateKey,root);context.setDefaultNamespacePrefix("ds");context.setIdAttributeNS(properties,null,"Id");signature.sign(context);
   String result=SecureXml.serialize(d);
   phase=Phase.SIGNATURE_SELF_CHECK;
   SignatureVerifier.verify(result,cert.getPublicKey());
   return result;
  }catch(Exception e){throw new CertificateValidationException(phase);}
 }
 private static Element element(Element parent,String ns,String name,String text){var e=parent.getOwnerDocument().createElementNS(ns,name);if(text!=null)e.setTextContent(text);parent.appendChild(e);return e;}
 private static String unsignedBase64(java.math.BigInteger value){byte[] bytes=value.toByteArray();if(bytes[0]==0)bytes=Arrays.copyOfRange(bytes,1,bytes.length);return Base64.getEncoder().encodeToString(bytes);}
}
