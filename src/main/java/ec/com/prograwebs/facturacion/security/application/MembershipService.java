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
        grants.lockCompany(company);
        access.require(company,"user:manage");
        if (!grants.isMember(user,company)) throw new NotFoundException("Member not found");
        UUID role=grants.role(code).orElseThrow(() -> new NotFoundException("Role not found"));
        if (!grants.permissions(actor,company).containsAll(grants.rolePermissions(role)))
            throw new AccessDeniedException("Cannot grant permissions not held by actor");
        grants.assignRole(user,company,role);
        grants.auditDetail(actor,company,null,"user.role.assign",user,java.util.Map.of("roleCode",code));
    }

    public void removeRole(UUID company,UUID user,String code) {
        UUID actor=access.require(company,"user:manage");
        grants.lockCompany(company);
        // Recheck after lock so concurrent revocation cannot authorize a stale grant.
        access.require(company,"user:manage");
        if (!grants.isMember(user,company)) throw new NotFoundException("Member not found");
        UUID role=grants.role(code).orElseThrow(() -> new NotFoundException("Role not found"));
        if (code.equals("COMPANY_ADMIN") && grants.isLastAdministrator(user,company))
            throw new ec.com.prograwebs.facturacion.common.exception.ConflictException("Cannot remove last administrator");
        grants.removeRole(user,company,role);
        grants.auditDetail(actor,company,null,"user.role.remove",user,java.util.Map.of("roleCode",code));
    }
    public void assignBranch(UUID company,UUID user,UUID branch) {
        UUID actor=access.require(company,"user:manage");
        if (!grants.isMember(user,company) || !grants.belongsToCompany(branch,company))
            throw new NotFoundException("Member or branch not found");
        grants.assignBranch(user,company,branch);
        grants.auditDetail(actor,company,branch,"user.branch.assign",user,java.util.Map.of("branchId",branch));
    }
    @Transactional(readOnly=true)
    public ec.com.prograwebs.facturacion.common.api.PageResponse<AccessRepository.Member> members(UUID company,int page,int size) {
        access.require(company,"user:manage");
        ec.com.prograwebs.facturacion.common.api.PageResponse.validate(page,size);
        return grants.members(company,page,size);
    }
    @Transactional(readOnly=true)
    public ec.com.prograwebs.facturacion.common.api.PageResponse<AccessRepository.AuditEvent> audit(UUID company,int page,int size) {
        UUID actor=access.require(company,"audit:read");
        ec.com.prograwebs.facturacion.common.api.PageResponse.validate(page,size);
        return grants.auditEvents(company,actor,page,size);
    }
}
