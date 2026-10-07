package ec.com.prograwebs.facturacion.report.api;
import static ec.com.prograwebs.facturacion.report.api.ReportContracts.*;
import ec.com.prograwebs.facturacion.report.application.ReportService;
import java.util.*;import java.time.LocalDate;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/companies/{company}/reports") public class ReportController {
 private final ReportService service;public ReportController(ReportService service){this.service=service;}
 @GetMapping("/totals")public Totals totals(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam DocumentKind kind,@RequestParam LocalDate from,@RequestParam LocalDate to){return service.totals(company,branchId,kind,from,to);}
 @GetMapping("/products")public List<Product> products(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam DocumentKind kind,@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.products(company,branchId,kind,from,to,page,size);}
 @GetMapping("/parties")public List<Party> parties(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam DocumentKind kind,@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.parties(company,branchId,kind,from,to,page,size);}
 @GetMapping("/taxes")public List<Tax> taxes(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam DocumentKind kind,@RequestParam LocalDate from,@RequestParam LocalDate to,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.taxes(company,branchId,kind,from,to,page,size);}
 @GetMapping("/inventory")public List<Stock> inventory(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.stock(company,branchId,page,size);}
}
