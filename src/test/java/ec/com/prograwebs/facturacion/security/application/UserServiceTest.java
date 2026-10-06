package ec.com.prograwebs.facturacion.security.application;

import ec.com.prograwebs.facturacion.common.exception.ConflictException;
import ec.com.prograwebs.facturacion.security.api.UserCreateRequest;
import ec.com.prograwebs.facturacion.security.infrastructure.UserCompanyRepository;
import ec.com.prograwebs.facturacion.security.infrastructure.UserRepository;
import ec.com.prograwebs.facturacion.company.infrastructure.CompanyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class UserServiceTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final CompanyRepository companyRepository = mock(CompanyRepository.class);
    private final UserCompanyRepository userCompanyRepository = mock(UserCompanyRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final CompanyAccess access=mock(CompanyAccess.class);
    private final ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository grants=
            mock(ec.com.prograwebs.facturacion.security.infrastructure.AccessRepository.class);

    private final UserService service = new UserService(
            userRepository,
            companyRepository,
            userCompanyRepository,
            passwordEncoder, access, grants
    );

    @Test
    void rejectsDuplicatedEmail() {
        UUID companyId = UUID.randomUUID();
        UserCreateRequest request = new UserCreateRequest(
                "admin@example.com",
                "password123",
                "Admin",
                companyId
        );

        when(userRepository.existsByEmailIgnoreCase(request.email())).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.createUser(request));

        verifyNoInteractions(companyRepository, passwordEncoder, userCompanyRepository);
    }
}
