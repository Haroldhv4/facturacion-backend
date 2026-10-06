package ec.com.prograwebs.facturacion.catalog.api;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

public final class CatalogContracts {
    private CatalogContracts() { }
    public enum LookupKind { categories, units }
    public enum ProductKind { PRODUCT, SERVICE }
    public record LookupRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9_-]{1,40}") String code,
        @NotBlank @Size(max=150) String name, boolean active) { }
    public record Lookup(UUID id,String code,String name,boolean active) { }
    public record TaxRequest(@NotBlank @Size(max=40) String code,@NotBlank @Size(max=150) String name,
        @NotBlank @Pattern(regexp="[0-9]{1,10}") String sriTaxCode,@NotBlank @Pattern(regexp="[0-9]{1,10}") String sriPercentageCode,
        @NotNull @DecimalMin("0") @DecimalMax("100") @Digits(integer=3,fraction=4) BigDecimal rate,
        @NotNull LocalDate validFrom,LocalDate validTo) { }
    public record Tax(UUID id,String code,String name,String sriTaxCode,String sriPercentageCode,
        BigDecimal rate,LocalDate validFrom,LocalDate validTo) { }
    public record ProductRequest(@NotBlank @Size(max=50) String sku,@NotBlank @Size(max=300) String name,
        @NotNull ProductKind kind,@NotNull UUID categoryId,@NotNull UUID unitId,
        @NotNull @DecimalMin("0") @Digits(integer=12,fraction=6) BigDecimal price,
        @NotNull @Size(max=10) List<@NotNull UUID> taxRateIds,boolean active,@PositiveOrZero long version) { }
    public record Product(UUID id,UUID companyId,String sku,String name,ProductKind kind,UUID categoryId,UUID unitId,
        BigDecimal price,boolean active,long version,List<Tax> taxes) { }
    public record Price(UUID id,BigDecimal price,UUID actorId,OffsetDateTime occurredAt) { }
}
