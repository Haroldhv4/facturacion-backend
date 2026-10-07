package ec.com.prograwebs.facturacion.customer.api;
import static ec.com.prograwebs.facturacion.customer.api.AddressContracts.*;import ec.com.prograwebs.facturacion.customer.application.AddressService;
import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;import jakarta.validation.Valid;import java.util.*;
@RestController @RequestMapping("/api/v1/companies/{company}/customers/{customer}/addresses")public class AddressController {
 private final AddressService service;public AddressController(AddressService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)public Address create(@PathVariable UUID company,@PathVariable UUID customer,@Valid @RequestBody Request r){return service.save(company,customer,null,r);}
 @PutMapping("/{id}")public Address update(@PathVariable UUID company,@PathVariable UUID customer,@PathVariable UUID id,@Valid @RequestBody Request r){return service.save(company,customer,id,r);}
 @GetMapping public List<Address> list(@PathVariable UUID company,@PathVariable UUID customer,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(company,customer,page,size);}
}
