package ec.com.prograwebs.facturacion.sri.api;
import static ec.com.prograwebs.facturacion.sri.api.SriContracts.*;
import ec.com.prograwebs.facturacion.sri.application.SriService;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpStatus;
@RestController @RequestMapping("/api/v1/companies/{company}/sri") public class SriController {
 private final SriService service;private final ec.com.prograwebs.facturacion.sri.application.RideService renderer;public SriController(SriService service,ec.com.prograwebs.facturacion.sri.application.RideService renderer){this.service=service;this.renderer=renderer;}
 @PutMapping("/branches/{branch}/configuration") @ResponseStatus(HttpStatus.NO_CONTENT)public void config(@PathVariable UUID company,@PathVariable UUID branch,@Valid @RequestBody Config r){service.configure(company,branch,r);}
 @GetMapping("/branches/{branch}/configuration")public Config configuration(@PathVariable UUID company,@PathVariable UUID branch,@RequestParam(defaultValue="1")int environment){return service.configuration(company,branch,environment);}
 @PutMapping(value="/certificate",consumes="multipart/form-data") @ResponseStatus(HttpStatus.NO_CONTENT)public void certificate(@PathVariable UUID company,@RequestPart("file")MultipartFile file,@RequestParam("password")String password)throws java.io.IOException{service.certificate(company,file.getBytes(),password.toCharArray());}
 @GetMapping("/certificate/status") public org.springframework.http.ResponseEntity<CertificateStatus> certificateStatus(@PathVariable UUID company){return org.springframework.http.ResponseEntity.ok().header("Cache-Control","no-store").body(service.certificateStatus(company));}
 @PostMapping("/invoices") @ResponseStatus(HttpStatus.CREATED)public Invoice issue(@PathVariable UUID company,@Valid @RequestBody Issue r){return service.issue(company,r);}
 @GetMapping("/invoices/{id}")public Invoice get(@PathVariable UUID company,@PathVariable UUID id){return service.get(company,id);}
 @GetMapping("/invoices/{id}/processing")public org.springframework.http.ResponseEntity<Processing> processing(@PathVariable UUID company,@PathVariable UUID id){return org.springframework.http.ResponseEntity.ok().header("Cache-Control","no-store").body(service.processing(company,id));}
 @GetMapping("/invoices/{id}/attempts")public org.springframework.http.ResponseEntity<List<Attempt>> attempts(@PathVariable UUID company,@PathVariable UUID id,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return org.springframework.http.ResponseEntity.ok().header("Cache-Control","no-store").body(service.attempts(company,id,page,size));}
 @GetMapping("/invoices")public List<Invoice> list(@PathVariable UUID company,@RequestParam UUID branchId,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="20")int size){return service.list(company,branchId,page,size);}
 @GetMapping(value="/invoices/{id}/ride.pdf",produces="application/pdf")public org.springframework.http.ResponseEntity<byte[]> ridePdf(@PathVariable UUID company,@PathVariable UUID id){return org.springframework.http.ResponseEntity.ok().header("Cache-Control","no-store").header("Content-Disposition","attachment; filename=ride-"+id+".pdf").body(renderer.renderPdf(company,id));}
 @PostMapping("/invoices/{id}/process")public Invoice process(@PathVariable UUID company,@PathVariable UUID id){return service.process(company,id);}
 @PostMapping("/invoices/{id}/sign")public Invoice sign(@PathVariable UUID company,@PathVariable UUID id){return service.sign(company,id);}
 @PostMapping("/invoices/{id}/authorization-query")public Invoice queryAuthorization(@PathVariable UUID company,@PathVariable UUID id){return service.queryAuthorization(company,id);}
 @GetMapping(value="/invoices/{id}/artifacts/{type}",produces="application/xml")public String artifact(@PathVariable UUID company,@PathVariable UUID id,@PathVariable Artifact type){return service.artifact(company,id,type);}
 @GetMapping(value="/invoices/{id}/ride",produces="text/html")public org.springframework.http.ResponseEntity<String> ride(@PathVariable UUID company,@PathVariable UUID id){return org.springframework.http.ResponseEntity.ok().header("Content-Security-Policy","default-src 'none'; style-src 'unsafe-inline'; frame-ancestors 'none'").header("Cache-Control","no-store").body(renderer.render(company,id));}
}

