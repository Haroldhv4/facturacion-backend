package ec.com.prograwebs.facturacion.sri.api;
import jakarta.validation.constraints.*;
import java.util.UUID;
import java.time.OffsetDateTime;
public final class SriContracts {
 private SriContracts(){}
 public enum FiscalProfile { GENERAL_NON_SPECIAL_NON_WITHHOLDING }
 public record Config(@Min(1)@Max(2)int environment,@NotBlank @Pattern(regexp="[0-9]{3}")String emissionPoint,@NotBlank @Size(max=300)String matrixAddress,@NotBlank @Size(max=300)String branchAddress,boolean accountingRequired,@NotBlank @Pattern(regexp="[0-9]{13}")String providerRuc,@NotNull FiscalProfile fiscalProfile,@NotNull java.time.LocalDate fiscalValidFrom,java.time.LocalDate fiscalValidTo){}
 public record Issue(@NotNull UUID requestId,@NotNull UUID saleId,@Min(1)@Max(2)int environment,@NotNull UUID paymentMethodId){}
 public record CertificateStatus(boolean configured){}
 public record Invoice(UUID id,UUID branchId,UUID saleId,int environment,String emissionPoint,long sequence,String accessKey,String status,int attempts,OffsetDateTime nextAttempt,OffsetDateTime createdAt){}
 public enum Artifact {GENERATED,SIGNED,AUTHORIZATION}
 public record Processing(UUID initiatedBy,OffsetDateTime initiatedAt,String authorizationNumber,OffsetDateTime authorizedAt){}
 @io.swagger.v3.oas.annotations.media.Schema(name="SriAttempt")
 public record Attempt(long id,String phase,String outcome,OffsetDateTime occurredAt,java.util.List<String> messageCodes,boolean responseReadable){}
}
