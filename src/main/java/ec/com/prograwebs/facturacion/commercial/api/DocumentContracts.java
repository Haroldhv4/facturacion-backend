package ec.com.prograwebs.facturacion.commercial.api;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;
import java.math.BigDecimal;import java.time.LocalDate;import java.util.*;
public final class DocumentContracts {
 private DocumentContracts(){}
 public enum Kind{PURCHASE,QUOTE,ORDER,SALE}
 public record LineRequest(@NotNull UUID productId,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=12,fraction=6)BigDecimal quantity,
  @NotNull @DecimalMin("0") @Digits(integer=12,fraction=6)BigDecimal unitPrice,@NotNull @DecimalMin("0") @Digits(integer=16,fraction=2)BigDecimal discount){}
 public record Create(@NotNull UUID requestId,@NotNull UUID warehouseId,@NotNull Kind kind,@NotNull UUID partyId,
  @NotNull LocalDate documentDate,@NotEmpty @Size(max=100)List<@Valid LineRequest> lines){}
 public record Action(@NotNull UUID requestId){}
 public record Conversion(@NotNull UUID requestId,@NotNull Kind targetKind){}
 public record ReceiptLine(@NotNull UUID lineId,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=12,fraction=6)BigDecimal quantity){}
 public record Receive(@NotNull UUID requestId,@NotEmpty @Size(max=100)List<@Valid ReceiptLine> lines){}
 public record TaxAmount(String code,String percentageCode,BigDecimal rate,BigDecimal base,BigDecimal amount){}
 public record Line(UUID id,UUID productId,String sku,String description,String productKind,BigDecimal quantity,BigDecimal unitPrice,
  BigDecimal discount,BigDecimal net,BigDecimal tax,BigDecimal total,List<TaxAmount> taxes,BigDecimal received){}
 public record Party(String identificationType,String identification,String legalName,String email,String address){}
 public record Document(UUID id,UUID companyId,UUID branchId,UUID warehouseId,Kind kind,String status,UUID partyId,UUID sourceId,
  LocalDate documentDate,BigDecimal net,BigDecimal tax,BigDecimal total,BigDecimal paid,BigDecimal balance,long version,Party party,List<Line> lines){}
}
