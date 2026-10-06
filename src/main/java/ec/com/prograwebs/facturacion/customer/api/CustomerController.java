package ec.com.prograwebs.facturacion.customer.api;

import ec.com.prograwebs.facturacion.customer.application.CustomerService;
import ec.com.prograwebs.facturacion.customer.domain.Customer;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/companies/{company}/customers")
public class CustomerController {
    private final CustomerService service;
    public CustomerController(CustomerService service) { this.service=service; }
    @PostMapping public ResponseEntity<CustomerResponse> create(@PathVariable UUID company,@Valid @RequestBody CustomerRequest request) {
        var response=service.create(company,request);
        return ResponseEntity.created(URI.create("/api/v1/companies/"+company+"/customers/"+response.id())).body(response);
    }
    @GetMapping("/{id}") public CustomerResponse get(@PathVariable UUID company,@PathVariable UUID id) { return service.get(company,id); }
    @PutMapping("/{id}") public CustomerResponse update(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody CustomerRequest request) {
        return service.update(company,id,request);
    }
    @GetMapping public PageResponse<CustomerResponse> list(@PathVariable UUID company,@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="20") int size,@RequestParam(defaultValue="") String q,
            @RequestParam(required=false) Customer.Status status,@RequestParam(defaultValue="legalName") String sort) {
        return service.list(company,page,size,q,status,sort);
    }
}
