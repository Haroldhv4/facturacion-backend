package ec.com.prograwebs.facturacion;
import ec.com.prograwebs.facturacion.commercial.domain.Amounts;
import ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.Tax;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import java.math.*;import java.time.*;import java.util.*;import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class AmountsTest {
 @Test void decimalDiscountAndConfiguredTax(){var tax=new Tax(UUID.randomUUID(),"TEST","Test","2","TEST",new BigDecimal("10"),LocalDate.of(2000,1,1),null);
  var line=Amounts.line(UUID.randomUUID(),"SKU","Test","PRODUCT",new BigDecimal("3"),new BigDecimal("0.335"),new BigDecimal("0.01"),List.of(tax),LocalDate.of(2026,1,1));
  assertEquals(new BigDecimal("1.00"),line.net());assertEquals(new BigDecimal("0.10"),line.tax());assertEquals(new BigDecimal("1.10"),line.total());}
 @Test void excessiveDiscountRejected(){assertThrows(IllegalArgumentException.class,()->Amounts.line(UUID.randomUUID(),"S","T","PRODUCT",BigDecimal.ONE,BigDecimal.ONE,BigDecimal.TEN,List.of(),LocalDate.now()));}
 @Test void expiredTaxRejected(){var tax=new Tax(UUID.randomUUID(),"TEST","Test","2","0",BigDecimal.ZERO,LocalDate.of(2000,1,1),LocalDate.of(2000,12,31));
  assertThrows(ConflictException.class,()->Amounts.line(UUID.randomUUID(),"S","T","PRODUCT",BigDecimal.ONE,BigDecimal.ONE,BigDecimal.ZERO,List.of(tax),LocalDate.of(2026,1,1)));}
}
