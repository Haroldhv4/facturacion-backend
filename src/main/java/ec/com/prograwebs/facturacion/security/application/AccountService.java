package ec.com.prograwebs.facturacion.security.application;
import ec.com.prograwebs.facturacion.security.infrastructure.*;
import ec.com.prograwebs.facturacion.common.api.PageResponse;
import ec.com.prograwebs.facturacion.common.exception.*;
import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.security.authentication.BadCredentialsException;
import java.util.*;
@Service @Transactional public class AccountService {
 private final CompanyAccess access;private final AccountRepository repo;private final AccessRepository grants;private final PasswordEncoder encoder;
 public AccountService(CompanyAccess access,AccountRepository repo,AccessRepository grants,PasswordEncoder encoder){this.access=access;this.repo=repo;this.grants=grants;this.encoder=encoder;}
 public void password(String current,String replacement){UUID actor=access.currentUser();if(!encoder.matches(current,repo.lockPassword(actor)))throw new BadCredentialsException("Invalid credentials");if(replacement.length()<12||replacement.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)throw new IllegalArgumentException("Invalid password length");repo.password(actor,encoder.encode(replacement));grants.audit(actor,null,"account.password.change",actor);}
 @Transactional(readOnly=true)public List<AccountRepository.Session> sessions(int page,int size){PageResponse.validate(page,size);return repo.sessions(access.currentUser(),page,size);}
 public void revoke(UUID session){UUID actor=access.currentUser();if(repo.revoke(actor,session)==0)throw new NotFoundException("Session not found");grants.audit(actor,null,"account.session.revoke",session);}
 public void revokeAll(){UUID actor=access.currentUser();repo.revokeAll(actor);grants.audit(actor,null,"account.sessions.revoke",actor);}
 @Transactional(readOnly=true)public List<AccountRepository.Role> roles(UUID company){access.require(company,"user:manage");return repo.roles();}
 public void removeBranch(UUID company,UUID user,UUID branch){UUID actor=access.require(company,"user:manage");grants.lockCompany(company);access.require(company,"user:manage");if(!grants.isMember(user,company)||!grants.belongsToCompany(branch,company))throw new NotFoundException("Member or branch not found");repo.removeBranch(user,company,branch);grants.audit(actor,company,"user.branch.remove",user);}
 public void removeMember(UUID company,UUID user){UUID actor=access.require(company,"user:manage");grants.lockCompany(company);access.require(company,"user:manage");if(!grants.isMember(user,company))throw new NotFoundException("Member not found");if(grants.isLastAdministrator(user,company))throw new ConflictException("Cannot remove last administrator");repo.removeMember(user,company);grants.audit(actor,company,"user.membership.remove",user);}
}
