package ec.com.prograwebs.facturacion.security.application;
import ec.com.prograwebs.facturacion.security.infrastructure.*;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import java.util.UUID;

@Service
public class BranchAccess {
    private final CompanyAccess access;private final AccessRepository grants;private final UserBranchRepository branches;
    public BranchAccess(CompanyAccess access,AccessRepository grants,UserBranchRepository branches){this.access=access;this.grants=grants;this.branches=branches;}
    public UUID require(UUID company,UUID branch,String permission){
        UUID actor=access.require(company,permission);
        if(!grants.belongsToCompany(branch,company))throw new NotFoundException("Branch not found");
        if(!grants.hasPermission(actor,company,"branch:all")&&!branches.existsByIdUserIdAndIdBranchId(actor,branch))throw new AccessDeniedException("Branch access denied");
        return actor;
    }
}
