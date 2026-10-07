package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.sri.infrastructure.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class SriSecurityTest {
 @Test void encryptedCertificatesAreRandomizedAndBoundToCompany(){var cipher=new SecretCipher(Base64.getEncoder().encodeToString(new byte[32]));UUID company=UUID.randomUUID();byte[] clear="test secret".getBytes(java.nio.charset.StandardCharsets.UTF_8);byte[] encrypted=cipher.encrypt(company,clear);assertArrayEquals(clear,cipher.decrypt(company,encrypted));assertFalse(Arrays.equals(encrypted,cipher.encrypt(company,clear)));assertThrows(IllegalArgumentException.class,()->cipher.decrypt(UUID.randomUUID(),encrypted));encrypted[15]^=1;assertThrows(IllegalArgumentException.class,()->cipher.decrypt(company,encrypted));}
 @Test void missingEncryptionKeyFailsClosed(){assertThrows(IllegalStateException.class,()->new SecretCipher("").encrypt(UUID.randomUUID(),new byte[]{1}));}
 @Test void soapParserRecognizesRejectionAndFault(){assertEquals("RECHAZADO",SoapSriGateway.parse("<r><estado>RECHAZADO</estado></r>").status());assertThrows(IllegalStateException.class,()->SoapSriGateway.parse("<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\"><s:Body><s:Fault/></s:Body></s:Envelope>"));}
 @Test void networkIsDisabledByDefault(){assertThrows(IllegalStateException.class,()->new SoapSriGateway(false,false).receive(1,"<test/>"));assertThrows(IllegalStateException.class,()->new SoapSriGateway(true,false).receive(2,"<test/>"));}
 @Test void rideEscapesUntrustedInvoiceText(){String html=new HtmlRideRenderer().render("<factura><razonSocial>&lt;script&gt;alert(1)&lt;/script&gt;</razonSocial></factura>","<autorizacion/>",1);assertFalse(html.contains("<script>"));assertTrue(html.contains("&lt;script&gt;"));assertTrue(html.contains("SIN VALIDEZ TRIBUTARIA"));}
}
