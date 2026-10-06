package ec.com.prograwebs.facturacion.catalog.api;
import static ec.com.prograwebs.facturacion.catalog.api.CatalogContracts.*;
import ec.com.prograwebs.facturacion.catalog.application.CatalogService;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/v1/companies/{company}/catalog")
public class CatalogController {
    private final CatalogService service; public CatalogController(CatalogService service){this.service=service;}
    @PostMapping("/lookups/{kind}") @ResponseStatus(HttpStatus.CREATED)
    public Lookup createLookup(@PathVariable UUID company,@PathVariable LookupKind kind,@Valid @RequestBody LookupRequest request){return service.saveLookup(company,kind,null,request);}
    @PutMapping("/lookups/{kind}/{id}") public Lookup updateLookup(@PathVariable UUID company,@PathVariable LookupKind kind,@PathVariable UUID id,@Valid @RequestBody LookupRequest request){return service.saveLookup(company,kind,id,request);}
    @GetMapping("/lookups/{kind}") public List<Lookup> lookups(@PathVariable UUID company,@PathVariable LookupKind kind,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.lookups(company,kind,page,size);}
    @PostMapping("/tax-rates") @ResponseStatus(HttpStatus.CREATED) public Tax tax(@PathVariable UUID company,@Valid @RequestBody TaxRequest request){return service.createTax(company,request);}
    @GetMapping("/tax-rates") public List<Tax> taxes(@PathVariable UUID company,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.taxes(company,page,size);}
    @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED) public Product create(@PathVariable UUID company,@Valid @RequestBody ProductRequest request){return service.saveProduct(company,null,request);}
    @PutMapping("/products/{id}") public Product update(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody ProductRequest request){return service.saveProduct(company,id,request);}
    @GetMapping("/products/{id}") public Product get(@PathVariable UUID company,@PathVariable UUID id){return service.get(company,id);}
    @GetMapping("/products") public PageResponse<Product> list(@PathVariable UUID company,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size,@RequestParam(defaultValue="")String q){return service.list(company,page,size,q);}
    @GetMapping("/products/{id}/prices") public List<Price> prices(@PathVariable UUID company,@PathVariable UUID id,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.prices(company,id,page,size);}
}
