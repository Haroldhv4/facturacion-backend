package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.sri.infrastructure.*;
import java.nio.file.*;
import java.security.*;
import java.util.concurrent.TimeUnit;
import javax.xml.crypto.dsig.*;
import javax.xml.crypto.dsig.dom.DOMValidateContext;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
class Pkcs12SignerTest {
 @TempDir static Path directory;
 static byte[] certificate;static PublicKey publicKey;
 static final char[] PASSWORD="synthetic-test-only".toCharArray();
 @BeforeAll static void generateCertificate()throws Exception{
  Path p=directory.resolve("synthetic.p12");String binary=Path.of(System.getProperty("java.home"),"bin",System.getProperty("os.name").startsWith("Windows")?"keytool.exe":"keytool").toString();
  var process=new ProcessBuilder(binary,"-genkeypair","-alias","test","-keyalg","RSA","-keysize","2048","-validity","2","-dname","CN=Synthetic Test Only,O=Test,C=EC","-storetype","PKCS12","-keystore",p.toString(),"-storepass",new String(PASSWORD)).redirectErrorStream(true).redirectOutput(directory.resolve("keytool.log").toFile()).start();
  assertTrue(process.waitFor(30,TimeUnit.SECONDS));assertEquals(0,process.exitValue());certificate=Files.readAllBytes(p);
  var store=KeyStore.getInstance("PKCS12");store.load(new java.io.ByteArrayInputStream(certificate),PASSWORD);publicKey=store.getCertificate("test").getPublicKey();
 }
 boolean valid(String xml)throws Exception{
  var d=SecureXml.parse(xml);d.getDocumentElement().setIdAttribute("id",true);
  var props=(org.w3c.dom.Element)d.getElementsByTagNameNS("http://uri.etsi.org/01903/v1.3.2#","SignedProperties").item(0);props.setIdAttribute("Id",true);
  var key=(org.w3c.dom.Element)d.getElementsByTagNameNS(XMLSignature.XMLNS,"KeyInfo").item(0);key.setIdAttribute("Id",true);
  var context=new DOMValidateContext(publicKey,d.getElementsByTagNameNS(XMLSignature.XMLNS,"Signature").item(0));
  // SRI explicitly requires SHA1; scoped only to this synthetic compatibility test.
  context.setProperty("org.jcp.xml.dsig.secureValidation",false);
  return XMLSignatureFactory.getInstance("DOM").unmarshalXMLSignature(context).validate(context);
 }
 @Test void signatureAndAllReferencesVerifyAndTamperingFails()throws Exception{
  String xml=new Pkcs12Signer().sign("<factura id=\"comprobante\"><value>original</value></factura>",certificate,PASSWORD);
  assertTrue(valid(xml));assertFalse(valid(xml.replace("original","changed")));
 }
 @Test void wrongPasswordIsRejectedWithoutExposingSecret(){
  var e=assertThrows(IllegalArgumentException.class,()->new Pkcs12Signer().sign("<factura id=\"comprobante\"/>",certificate,"wrong-password".toCharArray()));
  assertFalse(e.getMessage().contains("wrong-password"));
 }
}
