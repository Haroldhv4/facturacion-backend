package ec.com.prograwebs.facturacion.security;

import ec.com.prograwebs.facturacion.security.application.TokenService;
import ec.com.prograwebs.facturacion.security.infrastructure.SessionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class BearerTokenFilter extends OncePerRequestFilter {
    private final SessionRepository sessions;
    public BearerTokenFilter(SessionRepository sessions) { this.sessions=sessions; }
    @Override protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                             FilterChain chain) throws ServletException, IOException {
        String header=request.getHeader("Authorization");
        if (header!=null && header.startsWith("Bearer ") && header.length()==50) {
            sessions.authenticate(TokenService.hash(header.substring(7))).ifPresent(user -> {
                var context=SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new UsernamePasswordAuthenticationToken(user,null,List.of()));
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request,response);
    }
}
