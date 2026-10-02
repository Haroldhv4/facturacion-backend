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

@Service
@Transactional
public class UserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final UserCompanyRepository userCompanyRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            CompanyRepository companyRepository,
            UserCompanyRepository userCompanyRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.companyRepository = companyRepository;
        this.userCompanyRepository = userCompanyRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public UserResponse createUser(UserCreateRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("A user with the supplied email already exists");
        }

        Company company = companyRepository.findById(request.companyId())
                .orElseThrow(() -> new NotFoundException("Company not found"));

        User user = userRepository.save(
                new User(request.email(), passwordEncoder.encode(request.password()), request.fullName())
        );

        userCompanyRepository.save(new UserCompanyAssignment(user.getId(), company.getId()));

        return UserResponse.from(user, company.getId());
    }
}
