package ec.com.prograwebs.facturacion.report.application;
import static ec.com.prograwebs.facturacion.report.api.ReportContracts.*;
import ec.com.prograwebs.facturacion.report.infrastructure.ReportRepository;
import ec.com.prograwebs.facturacion.security.application.BranchAccess;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import java.util.*;import java.time.LocalDate;import java.time.temporal.ChronoUnit;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
@Service @Transactional(readOnly=true)public class ReportService {
 private final ReportRepository repo;private final BranchAccess access;public ReportService(ReportRepository repo,BranchAccess access){this.repo=repo;this.access=access;}
 private void validate(UUID company,UUID branch,LocalDate from,LocalDate to,int page,int size){access.require(company,branch,"report:read");PageResponse.validate(page,size);if(from==null||to==null||to.isBefore(from)||ChronoUnit.DAYS.between(from,to)>366)throw new IllegalArgumentException("Report range must be ordered and at most 366 days");}
 public Totals totals(UUID c,UUID b,DocumentKind k,LocalDate f,LocalDate t){validate(c,b,f,t,0,20);return repo.totals(c,b,k,f,t);}
 public List<Product> products(UUID c,UUID b,DocumentKind k,LocalDate f,LocalDate t,int p,int s){validate(c,b,f,t,p,s);return repo.products(c,b,k,f,t,p,s);}
 public List<Party> parties(UUID c,UUID b,DocumentKind k,LocalDate f,LocalDate t,int p,int s){validate(c,b,f,t,p,s);return repo.parties(c,b,k,f,t,p,s);}
 public List<Tax> taxes(UUID c,UUID b,DocumentKind k,LocalDate f,LocalDate t,int p,int s){validate(c,b,f,t,p,s);return repo.taxes(c,b,k,f,t,p,s);}
 public List<Stock> stock(UUID c,UUID b,int p,int s){access.require(c,b,"report:read");PageResponse.validate(p,s);return repo.stock(c,b,p,s);}
}
