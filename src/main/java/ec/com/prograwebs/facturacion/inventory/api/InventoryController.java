package ec.com.prograwebs.facturacion.inventory.api;
import static ec.com.prograwebs.facturacion.inventory.api.InventoryContracts.*;
import ec.com.prograwebs.facturacion.inventory.application.InventoryService;
import jakarta.validation.Valid;import java.util.*;import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/companies/{company}/inventory")
public class InventoryController {
 private final InventoryService service;public InventoryController(InventoryService service){this.service=service;}
 @PostMapping("/warehouses") @ResponseStatus(HttpStatus.CREATED)public Warehouse create(@PathVariable UUID company,@Valid @RequestBody WarehouseRequest r){return service.create(company,r);}
 @GetMapping("/warehouses")public List<Warehouse> warehouses(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.warehouses(company,branchId,page,size);}
 @GetMapping("/warehouses/{warehouse}/stock")public List<Stock> stock(@PathVariable UUID company,@PathVariable UUID warehouse,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.stocks(company,warehouse,page,size);}
 @GetMapping("/warehouses/{warehouse}/kardex/{product}")public List<Movement> kardex(@PathVariable UUID company,@PathVariable UUID warehouse,@PathVariable UUID product,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.kardex(company,warehouse,product,page,size);}
 @PostMapping("/warehouses/{warehouse}/adjustments")public List<Movement> adjust(@PathVariable UUID company,@PathVariable UUID warehouse,@Valid @RequestBody Adjustment r){return service.adjust(company,warehouse,r);}
 @PostMapping("/transfers")public List<Movement> transfer(@PathVariable UUID company,@Valid @RequestBody Transfer r){return service.transfer(company,r);}
}
