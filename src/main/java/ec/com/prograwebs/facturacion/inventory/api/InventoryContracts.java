package ec.com.prograwebs.facturacion.inventory.api;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

public final class InventoryContracts {
    private InventoryContracts(){}
    public record WarehouseRequest(@NotNull UUID branchId,@NotBlank @Size(max=40) String code,@NotBlank @Size(max=150)String name,boolean active){}
    public record Warehouse(UUID id,UUID branchId,String code,String name,boolean active){}
    public record Adjustment(@NotNull UUID requestId,@NotNull UUID productId,@NotNull @Digits(integer=12,fraction=6) BigDecimal delta,
        @NotNull @DecimalMin("0") @Digits(integer=12,fraction=6) BigDecimal unitCost,@NotBlank @Size(max=300)String reason){}
    public record Transfer(@NotNull UUID requestId,@NotNull UUID sourceWarehouseId,@NotNull UUID targetWarehouseId,@NotNull UUID productId,
        @NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=12,fraction=6) BigDecimal quantity,@NotBlank @Size(max=300)String reason){}
    public record Stock(UUID productId,BigDecimal quantity,BigDecimal averageCost){}
    public record Movement(UUID id,UUID operationId,UUID warehouseId,UUID productId,BigDecimal quantity,BigDecimal balance,BigDecimal unitCost,String reason,OffsetDateTime occurredAt){}
}
