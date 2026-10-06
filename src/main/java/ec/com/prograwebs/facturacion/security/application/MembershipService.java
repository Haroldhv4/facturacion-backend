package ec.com.prograwebs.facturacion.security.application;

import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
@Transactional
public class MembershipService {
    private final CompanyAccess access;
    private final AccessRepository grants;
    public MembershipService(CompanyAccess access,AccessRepository grants) { this.access=access; this.grants=grants; }
    @Transactional(readOnly=true)
    public java.util.List<AccessRepository.CompanyContext> contexts() { return grants.contexts(access.currentUser()); }

    public void assignRole(UUID company,UUID user,String code) {
        UUID actor=access.require(company,"user:manage");
        if (!grants.isMember(user,company)) throw new NotFoundException("Member not found");
        UUID role=grants.role(code).orElseThrow(() -> new NotFoundException("Role not found"));
        if (!grants.permissions(actor,company).containsAll(grants.rolePermissions(role)))
            throw new AccessDeniedException("Cannot grant permissions not held by actor");
        grants.assignRole(user,company,role);
        grants.audit(actor,company,"user.role.assign",user);
    }
}
