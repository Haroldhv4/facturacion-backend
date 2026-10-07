package ec.com.prograwebs.facturacion.payment.application;
import static ec.com.prograwebs.facturacion.payment.api.PaymentContracts.*;
import ec.com.prograwebs.facturacion.payment.infrastructure.PaymentRepository;
import ec.com.prograwebs.facturacion.commercial.infrastructure.DocumentRepository;
import ec.com.prograwebs.facturacion.commercial.api.DocumentContracts.Kind;
import ec.com.prograwebs.facturacion.security.application.*;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.util.*;
@Service @Transactional public class PaymentService {
 private final PaymentRepository repo;private final DocumentRepository docs;private final CompanyAccess companyAccess;private final BranchAccess access;private final OperationRepository operations;
 public PaymentService(PaymentRepository repo,DocumentRepository docs,CompanyAccess companyAccess,BranchAccess access,OperationRepository operations){this.repo=repo;this.docs=docs;this.companyAccess=companyAccess;this.access=access;this.operations=operations;}
 public Method createMethod(UUID company,MethodRequest r){UUID actor=companyAccess.require(company,"payment:write");UUID id=UUID.randomUUID();repo.saveMethod(company,id,r);operations.audit(actor,company,null,"paymentMethod.create",id,r);return repo.method(company,id);}
 @Transactional(readOnly=true)public List<Method> methods(UUID company,int page,int size){companyAccess.require(company,"payment:read");PageResponse.validate(page,size);return repo.methods(company,page,size);}
 public Payment pay(UUID company,UUID document,Pay r){
  var d=docs.get(company,document,true);UUID actor=access.require(company,d.branchId(),"payment:write");
  UUID existing=operations.reserve(company,r.requestId(),"payment.post",List.of(document,r));if(existing!=null)return repo.payment(company,existing);
  if(!((d.kind()==Kind.SALE&&d.status().equals("CONFIRMED"))||(d.kind()==Kind.PURCHASE&&d.status().equals("RECEIVED"))))throw new ConflictException("Document is not payable");
  if(r.amount().signum()<=0)throw new IllegalArgumentException("Positive amount required");if(!repo.method(company,r.methodId()).active())throw new ConflictException("Inactive payment method");
  UUID id=UUID.randomUUID();repo.post(company,document,id,actor,r);operations.audit(actor,company,d.branchId(),"payment.post",id,Map.of("documentId",document,"beforePaid",d.paid(),"amount",r.amount(),"afterPaid",d.paid().add(r.amount())));operations.complete(company,r.requestId(),id);return repo.payment(company,id);
 }
 public Payment voidPayment(UUID company,UUID id,VoidPayment r){
  var p=repo.payment(company,id);var d=docs.get(company,p.documentId(),true);UUID actor=access.require(company,d.branchId(),"payment:write");
  if(operations.reserve(company,r.requestId(),"payment.void",List.of(id,r))!=null)return repo.payment(company,id);
  repo.voidPayment(company,p);operations.audit(actor,company,d.branchId(),"payment.void",id,r);operations.complete(company,r.requestId(),id);return repo.payment(company,id);
 }
 @Transactional(readOnly=true)public List<Payment> list(UUID company,UUID document,int page,int size){var d=docs.get(company,document,false);access.require(company,d.branchId(),"payment:read");PageResponse.validate(page,size);return repo.payments(company,document,page,size);}
}
