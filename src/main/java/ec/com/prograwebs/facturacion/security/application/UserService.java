package ec.com.prograwebs.facturacion.security.application;

import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.common.exception.NotFoundException;
import ec.com.prograwebs.facturacion.company.domain.Company;
import ec.com.prograwebs.facturacion.company.infrastructure.CompanyRepository;
import ec.com.prograwebs.facturacion.security.api.UserCreateRequest;
import ec.com.prograwebs.facturacion.security.api.UserResponse;
import ec.com.prograwebs.facturacion.security.domain.User;
import ec.com.prograwebs.facturacion.security.domain.UserCompanyAssignment;
import ec.com.prograwebs.facturacion.security.infrastructure.UserCompanyRepository;
import ec.com.prograwebs.facturacion.security.infrastructure.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.Locale;

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final UserCompanyRepository userCompanyRepository;
    private final PasswordEncoder passwordEncoder;
    private final CompanyAccess access;
    private final ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository grants;

    public UserService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            UserCompanyRepository userCompanyRepository,
            PasswordEncoder passwordEncoder, CompanyAccess access,
            ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository grants) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.userCompanyRepository = userCompanyRepository;
        this.passwordEncoder = passwordEncoder;
        this.access=access;
        this.grants=grants;
    }

    public UserResponse createUser(UserCreateRequest request) {
        UUID actor=access.require(request.companyId(),"user:manage");
        String email=request.email().trim().toLowerCase(Locale.ROOT);
        if (request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes");
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user with the supplied email already exists");
        }

        Company company = companyRepository.findById(request.companyId())
                .orElseThrow(() -> new NotFoundException("Company not found"));

        User user = userRepository.saveAndFlush(
                new User(email, passwordEncoder.encode(request.password()), request.fullName())
        );

        userCompanyRepository.save(new UserCompanyAssignment(user.getId(), company.getId()));
        grants.audit(actor,company.getId(),"user.create",user.getId());

        return UserResponse.from(user, company.getId());
    }
}
