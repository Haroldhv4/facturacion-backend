package ec.com.prograwebs.facturacion.commercial.api;
import static ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.*;
import ec.com.prograwebs.facturacion.commercial.application.DocumentService;
import jakarta.validation.Valid;import java.util.*;import org.springframework.web.bind.annotation.*;import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/companies/{company}/documents") public class DocumentController {
 private final DocumentService service;public DocumentController(DocumentService service){this.service=service;}
 @PostMapping @ResponseStatus(HttpStatus.CREATED)public Document create(@PathVariable UUID company,@Valid @RequestBody Create r){return service.create(company,r);}
 @GetMapping("/{id}")public Document get(@PathVariable UUID company,@PathVariable UUID id){return service.get(company,id);}
 @GetMapping public List<Document> list(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam Kind kind,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(company,branchId,kind,page,size);}
 @PostMapping("/{id}/confirm")public Document confirm(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody Action r){return service.confirm(company,id,r);}
 @PostMapping("/{id}/receipts")public Document receive(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody Receive r){return service.receive(company,id,r);}
 @PostMapping("/{id}/convert")public Document convert(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody Conversion r){return service.convert(company,id,r);}
 @PostMapping("/{id}/cancel")public Document cancel(@PathVariable UUID company,@PathVariable UUID id,@Valid @RequestBody Action r){return service.cancel(company,id,r);}
}
