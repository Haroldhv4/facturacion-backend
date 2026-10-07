package ec.com.prograwebs.facturacion.report.api;
import java.math.BigDecimal;
import java.util.UUID;
public final class ReportContracts {
 private ReportContracts(){}
 public enum DocumentKind {SALE,PURCHASE}
 public record Totals(long documents,BigDecimal net,BigDecimal tax,BigDecimal total,BigDecimal paid,BigDecimal balance){}
 public record Product(UUID productId,String sku,String name,BigDecimal quantity,BigDecimal net,BigDecimal tax,BigDecimal total){}
 public record Party(UUID partyId,String name,long documents,BigDecimal total,BigDecimal balance){}
 public record Tax(String code,String percentageCode,BigDecimal rate,BigDecimal base,BigDecimal amount){}
 public record Stock(UUID warehouseId,UUID productId,String sku,String name,BigDecimal quantity,BigDecimal averageCost,BigDecimal value){}
}
