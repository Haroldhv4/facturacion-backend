package ec.com.prograwebs.facturacion.payment.api;
import static ec.com.prograwebs.facturacion.payment.api.PaymentContracts.*;
import ec.com.prograwebs.facturacion.payment.application.PaymentService;
import jakarta.validation.Valid;import java.util.*;import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/companies/{company}/payments") public class PaymentController {
 private final PaymentService service;public PaymentController(PaymentService service){this.service=service;}
 @PostMapping("/methods") @ResponseStatus(HttpStatus.CREATED)public Method method(@PathVariable UUID company,@Valid @RequestBody MethodRequest r){return service.createMethod(company,r);}
 @GetMapping("/methods")public List<Method> methods(@PathVariable UUID company,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.methods(company,page,size);}
 @PostMapping("/documents/{document}") @ResponseStatus(HttpStatus.CREATED)public Payment pay(@PathVariable UUID company,@PathVariable UUID document,@Valid @RequestBody Pay r){return service.pay(company,document,r);}
 @GetMapping("/documents/{document}")public List<Payment> list(@PathVariable UUID company,@PathVariable UUID document,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(company,document,page,size);}
 @PostMapping("/{id}/void")public Payment cancel(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody VoidPayment r){return service.voidPayment(company,id,r);}
}
