package ec.com.prograwebs.facturacion.security.application;
import ec.com.prograwebs.facturacion.security.infrastructure.*;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.util.*;
@Service @Transactional public class InvitationService {
 private final CompanyAccess access;private final InvitationRepository repo;private final AccessRepository grants;
 public InvitationService(CompanyAccess access,InvitationRepository repo,AccessRepository grants){this.access=access;this.repo=repo;this.grants=grants;}
 public UUID invite(UUID company,String email){UUID actor=access.require(company,"user:manage");grants.lockCompany(company);access.require(company,"user:manage");UUID id=repo.create(company,actor,email.trim().toLowerCase(Locale.ROOT));grants.audit(actor,company,"invitation.create",id);return id;}
 @Transactional(readOnly=true)public List<InvitationRepository.Invitation> list(int page,int size){PageResponse.validate(page,size);return repo.list(access.currentUser(),page,size);}
 public void accept(UUID id){UUID actor=access.currentUser();UUID company=repo.accept(actor,id);grants.audit(actor,company,"invitation.accept",id);}
 public void revoke(UUID company,UUID id){UUID actor=access.require(company,"user:manage");grants.lockCompany(company);access.require(company,"user:manage");repo.revoke(company,id);grants.audit(actor,company,"invitation.revoke",id);}
}

