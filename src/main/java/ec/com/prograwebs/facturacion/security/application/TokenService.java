package ec.com.prograwebs.facturacion.security.application;

import ec.com.prograwebs.facturacion.security.domain.UserStatus;
import ec.com.prograwebs.facturacion.security.infrastructure.SessionRepository;
import ec.com.prograwebs.facturacion.security.infrastructure.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenService {
    private final UserRepository users;
    private final SessionRepository sessions;
    private final PasswordEncoder encoder;
    private final SecureRandom random = new SecureRandom();
    private final String dummyHash;
    private final ec.com.prograwebs.facturacion.security.infrastructure.LoginAttemptRepository attempts;
    public TokenService(UserRepository users, SessionRepository sessions, PasswordEncoder encoder,
                        ec.com.prograwebs.facturacion.security.infrastructure.LoginAttemptRepository attempts) {
        this.users=users; this.sessions=sessions; this.encoder=encoder;
        this.attempts=attempts;
        this.dummyHash=encoder.encode(UUID.randomUUID().toString());
    }
    public record Tokens(String accessToken, String refreshToken, String tokenType, long expiresIn) {
        @Override public String toString() { return "Tokens[REDACTED]"; }
    }
    @Transactional
    public Tokens login(String email, String password) {
        String normalized=email.trim().toLowerCase(Locale.ROOT);
        String identity=hash(normalized);
        if (attempts.record(identity)>10) throw new ec.com.prograwebs.facturacion.common.exception.TooManyAttemptsException();
        var user = users.findByEmailIgnoreCase(normalized);
        boolean matches=encoder.matches(password, user.map(u -> u.getPasswordHash()).orElse(dummyHash));
        if (!matches || user.isEmpty() || user.get().getStatus()!=UserStatus.ACTIVE) throw invalid();
        attempts.clear(identity);
        return issue(user.get().getId());
    }
    public Tokens issue(UUID user) {
        String access = randomToken(), refresh = randomToken();
        UUID session = UUID.randomUUID();
        var now = OffsetDateTime.now(ZoneOffset.UTC);
        sessions.create(session,user,hash(access),now.plusMinutes(10),now.plusDays(7));
        sessions.addRefresh(session,hash(refresh));
        return new Tokens(access,refresh,"Bearer",600);
    }
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public Tokens refresh(String token) {
        String oldHash = hash(token);
        var session = sessions.lockRefresh(oldHash).orElseThrow(TokenService::invalid);
        if (session.consumed() || session.revoked() || !session.active()
                || !session.expires().isAfter(OffsetDateTime.now(ZoneOffset.UTC))) {
            sessions.revoke(session.id());
            throw invalid();
        }
        String access=randomToken(), refresh=randomToken();
        var expiry=OffsetDateTime.now(ZoneOffset.UTC).plusMinutes(10);
        if (expiry.isAfter(session.expires())) expiry=session.expires();
        sessions.rotate(session.id(),oldHash,hash(access),expiry);
        sessions.addRefresh(session.id(),hash(refresh));
        long seconds=Math.max(0,java.time.Duration.between(OffsetDateTime.now(ZoneOffset.UTC),expiry).getSeconds());
        return new Tokens(access,refresh,"Bearer",seconds);
    }
    @Transactional
    public void logout(UUID user, String access) { sessions.logout(user,hash(access)); }
    private String randomToken() {
        byte[] bytes = new byte[32]; random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    public static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
    private static BadCredentialsException invalid() { return new BadCredentialsException("Invalid credentials"); }
}
