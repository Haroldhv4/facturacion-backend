package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.sri.domain.AccessKey;
import ec.com.prograwebs.facturacion.sri.infrastructure.SecureXml;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class SriPrimitivesTest {
 @Test void officialAccessKeyExample(){assertEquals("2110201101179214673900110020010000000011234567813",AccessKey.invoice(LocalDate.of(2011,10,21),"1792146739001",1,"002","001",1,"12345678"));}
 @Test void invalidComponentsAndExhaustion(){assertThrows(IllegalArgumentException.class,()->AccessKey.invoice(LocalDate.now(),"1792146739001",1,"001","001",1000000000L,"12345678"));assertThrows(IllegalArgumentException.class,()->AccessKey.digit("1"));}
 @Test void externalEntitiesAreRejected(){assertThrows(IllegalArgumentException.class,()->SecureXml.parse("<!DOCTYPE x [<!ENTITY e SYSTEM 'file:///etc/passwd'>]><x>&e;</x>"));}
 @Test void xsdRejectsInvalidInvoice(){assertThrows(IllegalArgumentException.class,()->SecureXml.validateInvoice("<factura/>"));}
}
