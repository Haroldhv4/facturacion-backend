package ec.com.prograwebs.facturacion.payment.api;
import jakarta.validation.constraints.*;import java.util.*;import java.math.BigDecimal;import java.time.OffsetDateTime;
public final class PaymentContracts {
 private PaymentContracts(){}
 public record MethodRequest(@NotBlank @Size(max=40)String code,@NotBlank @Size(max=150)String name,@NotBlank @Pattern(regexp="[0-9]{2}")String sriCode,boolean active){}
 public record Method(UUID id,String code,String name,String sriCode,boolean active){}
 public record Pay(@NotNull UUID requestId,@NotNull UUID methodId,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=16,fraction=2)BigDecimal amount,@Size(max=200)String reference){}
 public record VoidPayment(@NotNull UUID requestId,@NotBlank @Size(max=300)String reason){}
 public record Payment(UUID id,UUID documentId,UUID methodId,BigDecimal amount,String reference,String status,OffsetDateTime occurredAt){}
}
