package ec.com.prograwebs.facturacion.purchase.api;
import static ec.com.prograwebs.facturacion.purchase.api.SupplierContracts.*;
import ec.com.prograwebs.facturacion.purchase.application.SupplierService;
import jakarta.validation.Valid;import java.util.*;import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/companies/{company}/suppliers") public class SupplierController {
 private final SupplierService service;public SupplierController(SupplierService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)public Supplier create(@PathVariable UUID company,@Valid @RequestBody Request r){return service.save(company,null,r);}
 @PutMapping("/{id}")public Supplier update(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody Request r){return service.save(company,id,r);}
 @GetMapping("/{id}")public Supplier get(@PathVariable UUID company,@PathVariable UUID id){return service.get(company,id);}
 @GetMapping public List<Supplier> list(@PathVariable UUID company,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(company,page,size);}
}
