package ec.com.prograwebs.facturacion.sri.application;
import static ec.com.prograwebs.facturacion.sri.api.SriContracts.*;
import ec.com.prograwebs.facturacion.sri.domain.*;
import ec.com.prograwebs.facturacion.sri.infrastructure.*;
import ec.com.prograwebs.facturacion.commercial.infrastructure.DocumentRepository;
import ec.com.prograwebs.facturacion.payment.infrastructure.PaymentRepository;
import ec.com.prograwebs.facturacion.security.application.*;
import ec.com.prograwebs.facturacion.common.infrastructure.OperationRepository;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.util.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
@Service @Transactional public class SriService {
 private final SriRepository repo;private final DocumentRepository documents;private final PaymentRepository payments;private final BranchAccess access;private final CompanyAccess companies;private final OperationRepository operations;private final InvoiceXml xml;private final XmlSigner signer;private final SecretCipher cipher;private final SriGateway gateway;private final int delay;private final org.springframework.transaction.support.TransactionTemplate transaction;
 public SriService(SriRepository repo,DocumentRepository documents,PaymentRepository payments,BranchAccess access,CompanyAccess companies,OperationRepository operations,InvoiceXml xml,XmlSigner signer,SecretCipher cipher,SriGateway gateway,@Value("${app.sri.retry-delay-seconds:60}")int delay,org.springframework.transaction.PlatformTransactionManager manager){this.repo=repo;this.documents=documents;this.payments=payments;this.access=access;this.companies=companies;this.operations=operations;this.xml=xml;this.signer=signer;this.cipher=cipher;this.gateway=gateway;this.delay=Math.max(0,delay);this.transaction=new org.springframework.transaction.support.TransactionTemplate(manager);}
 public void configure(UUID company,UUID branch,Config r){UUID actor=access.require(company,branch,"sri:configure");if(r.fiscalProfile()==null||r.fiscalValidFrom()==null||(r.fiscalValidTo()!=null&&r.fiscalValidTo().isBefore(r.fiscalValidFrom())))throw new IllegalArgumentException("Explicit fiscal profile and valid date interval required");repo.config(company,branch,r);operations.audit(actor,company,branch,"sri.configure",branch,r);}
 public void certificate(UUID company,byte[] bytes,char[] password){
  UUID actor=companies.require(company,"sri:configure");if(bytes.length==0||bytes.length>1_000_000||password.length>256)throw new IllegalArgumentException("Invalid certificate size");
  try{signer.sign("<factura id=\"comprobante\"/>",bytes,password);
   var stream=new ByteArrayOutputStream();try(var out=new DataOutputStream(stream)){out.writeInt(password.length);for(char c:password)out.writeChar(c);out.writeInt(bytes.length);out.write(bytes);}
   byte[] clear=stream.toByteArray();try{repo.certificate(company,cipher.encrypt(company,clear));}finally{Arrays.fill(clear,(byte)0);}
   operations.audit(actor,company,null,"sri.certificate.replace",company,Map.of("configured",true));
  }catch(IOException e){throw new IllegalStateException("Cannot store certificate");}finally{Arrays.fill(password,'\0');Arrays.fill(bytes,(byte)0);}
 }
 @Transactional(readOnly=true) public CertificateStatus certificateStatus(UUID company){companies.require(company,"sri:configure");return new CertificateStatus(repo.hasCertificate(company));}
 public Invoice issue(UUID company,Issue r){
  var sale=documents.get(company,r.saleId(),true);UUID actor=access.require(company,sale.branchId(),"sri:write");
  UUID previous=operations.reserve(company,r.requestId(),"sri.issue",r);if(previous!=null)return repo.get(company,previous,false);
  if(repo.forSale(company,sale.id(),r.environment()).isPresent())throw new ConflictException("Sale already has an electronic invoice in this environment");
  var issuer=repo.issuer(company,sale.branchId(),r.environment(),sale.documentDate());var payment=payments.method(company,r.paymentMethodId());if(!payment.active())throw new ConflictException("Inactive payment method");
  long sequence=repo.sequence(company,sale.branchId(),r.environment(),issuer.emissionPoint());String numeric=String.format(Locale.ROOT,"%08d",new java.security.SecureRandom().nextInt(100_000_000));
  String key=AccessKey.invoice(sale.documentDate(),issuer.ruc(),r.environment(),issuer.establishment(),issuer.emissionPoint(),sequence,numeric);
  String generated=xml.generate(sale,issuer,r.environment(),sequence,key,payment.sriCode());UUID id=UUID.randomUUID();repo.create(company,sale.branchId(),id,r,issuer.emissionPoint(),sequence,key,generated);operations.complete(company,r.requestId(),id);operations.audit(actor,company,sale.branchId(),"sri.issue",id,Map.of("saleId",sale.id(),"accessKey",key));return repo.get(company,id,false);
 }
 @Transactional(readOnly=true)public Config configuration(UUID company,UUID branch,int environment){access.require(company,branch,"sri:read");return repo.configuration(company,branch,environment);}
 @Transactional(readOnly=true)public Invoice get(UUID company,UUID id){var invoice=repo.get(company,id,false);access.require(company,invoice.branchId(),"sri:read");return invoice;}
 @Transactional(readOnly=true)public List<Invoice> list(UUID company,UUID branch,int page,int size){access.require(company,branch,"sri:read");PageResponse.validate(page,size);return repo.list(company,branch,page,size);}
 @Transactional(readOnly=true)public String artifact(UUID company,UUID id,Artifact type){get(company,id);return repo.artifact(company,id,type);}
 @Transactional(readOnly=true)public Processing processing(UUID company,UUID id){get(company,id);return repo.processing(company,id);}
 @Transactional(readOnly=true)public List<Attempt> attempts(UUID company,UUID id,int page,int size){get(company,id);PageResponse.validate(page,size);return repo.attempts(company,id,page,size).stream().map(row->{
  var codes=new LinkedHashSet<String>();boolean readable=false;
  if(row.response()!=null)try{var nodes=SecureXml.parse(row.response()).getElementsByTagNameNS("*","identificador");
   for(int i=0;i<nodes.getLength()&&codes.size()<20;i++){String code=nodes.item(i).getTextContent().trim();if(code.matches("[0-9]{1,6}"))codes.add(code);}readable=true;
  }catch(IllegalArgumentException e){/* Historical malformed responses remain evidence, never API payloads. */}
  return new Attempt(row.id(),row.phase(),row.outcome(),row.occurredAt(),List.copyOf(codes),readable);
 }).toList();}
 public Invoice sign(UUID company,UUID id){var invoice=repo.get(company,id,true);access.require(company,invoice.branchId(),"sri:write");signLocked(company,id,invoice);return repo.get(company,id,false);}
 @Transactional(propagation=org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
 public Invoice process(UUID company,UUID id){
  transaction.executeWithoutResult(status->{
   var invoice=repo.get(company,id,true);UUID actor=access.require(company,invoice.branchId(),"sri:write");
   if(invoice.environment()!=1)throw new IllegalArgumentException("Production SRI is disabled");
   signLocked(company,id,invoice);repo.start(company,id,actor);
   operations.audit(actor,company,invoice.branchId(),"sri.processing.start",id,Map.of("environment",1));
  });
  // Signature and intention are committed BEFORE any network operation. A crash can
  // only retry the same signed bytes and must query authorization before reception.
  return transaction.execute(status->{var invoice=repo.get(company,id,true);UUID actor=access.require(company,invoice.branchId(),"sri:write");return advance(company,id,invoice,actor,false);});
 }
 public Invoice queryAuthorization(UUID company,UUID id){var invoice=repo.get(company,id,true);UUID actor=access.require(company,invoice.branchId(),"sri:write");if(invoice.status().equals("GENERATED"))throw new ConflictException("Signed invoice required");return advance(company,id,invoice,actor,true);}
 public boolean processDue(){var job=repo.due();if(job.isEmpty())return false;var j=job.get();advance(j.company(),j.invoice(),repo.get(j.company(),j.invoice(),false),j.actor(),false);return true;}
 private Invoice advance(UUID company,UUID id,Invoice invoice,UUID actor,boolean queryOnly){
  if(Set.of("AUTHORIZED","REJECTED").contains(invoice.status()))return invoice;
  if(invoice.nextAttempt()!=null&&invoice.nextAttempt().isAfter(OffsetDateTime.now()))throw new ConflictException("Retry is not due yet");
  try{
   // Query first after any ambiguous attempt. Never allocate a new key or re-sign on retry.
   {var reply=gateway.authorize(invoice.environment(),invoice.accessKey());repo.attempt(company,id,"AUTHORIZATION",reply.status(),reply.xml());
    if(reply.status().equals("AUTORIZADO")){var evidence=AuthorizationValidator.validate(reply.xml(),invoice.accessKey(),invoice.environment(),repo.artifact(company,id,Artifact.SIGNED));repo.authorized(company,id,evidence);repo.transition(company,id,"AUTHORIZED",reply.xml(),delay);operations.audit(actor,company,invoice.branchId(),"sri.authorized",id,Map.of("accessKey",invoice.accessKey()));return repo.get(company,id,false);}
    if(Set.of("NO AUTORIZADO","RECHAZADO").contains(reply.status())){AuthorizationValidator.validateRejection(reply.xml(),invoice.accessKey(),invoice.environment(),repo.artifact(company,id,Artifact.SIGNED));repo.transition(company,id,"REJECTED",reply.xml(),delay);operations.audit(actor,company,invoice.branchId(),"sri.rejected",id,Map.of("accessKey",invoice.accessKey()));return repo.get(company,id,false);}
    if(queryOnly||invoice.status().equals("RECEIVED")){repo.transition(company,id,invoice.status(),null,delay);return repo.get(company,id,false);}
   }
   var reply=gateway.receive(invoice.environment(),repo.artifact(company,id,Artifact.SIGNED));repo.attempt(company,id,"RECEPTION",reply.status(),reply.xml());
   String state=receptionState(reply);
   repo.transition(company,id,state,null,Math.min(3600,delay*(1+Math.min(invoice.attempts(),59))));
  }catch(IllegalStateException|IllegalArgumentException e){repo.attempt(company,id,"TRANSPORT","RETRY_PENDING",null);repo.transition(company,id,"RETRY_PENDING",null,Math.min(3600,delay*(1+Math.min(invoice.attempts(),59))));}
  operations.audit(actor,company,invoice.branchId(),"sri.process",id,Map.of("attempt",invoice.attempts()+1));return repo.get(company,id,false);
 }
 private void signLocked(UUID company,UUID id,Invoice invoice){
  if(invoice.status().equals("GENERATED")){
   byte[] clear=cipher.decrypt(company,repo.certificate(company));char[] password=null;byte[] cert=null;
   try(var in=new DataInputStream(new ByteArrayInputStream(clear))){int count=in.readInt();if(count<0||count>256)throw new IllegalArgumentException("Invalid certificate bundle");password=new char[count];for(int i=0;i<count;i++)password[i]=in.readChar();int length=in.readInt();if(length<1||length>1_000_000)throw new IllegalArgumentException("Invalid certificate bundle");cert=in.readNBytes(length);String signed=signer.sign(repo.artifact(company,id,Artifact.GENERATED),cert,password);SecureXml.validateInvoice(signed);if(signed.getBytes(StandardCharsets.UTF_8).length>320_000)throw new IllegalArgumentException("Signed invoice exceeds SRI individual size limit");repo.signed(company,id,signed);
   }catch(IOException e){throw new IllegalStateException("Cannot read certificate bundle");}finally{Arrays.fill(clear,(byte)0);if(password!=null)Arrays.fill(password,'\0');if(cert!=null)Arrays.fill(cert,(byte)0);}
  }
 }
 private String receptionState(SriGateway.Reply reply){
  if(reply.status().equals("RECIBIDA"))return "RECEIVED";
  if(!reply.status().equals("DEVUELTA"))return "RETRY_PENDING";
  var codes=SecureXml.parse(reply.xml()).getElementsByTagName("identificador");boolean registered=false,temporary=false;
  for(int i=0;i<codes.getLength();i++){String code=codes.item(i).getTextContent().trim();if(Set.of("43","70").contains(code))registered=true;else if(code.equals("50"))temporary=true;else return "REJECTED";}
  return registered?"RECEIVED":temporary||codes.getLength()==0?"RETRY_PENDING":"REJECTED";
 }
}

