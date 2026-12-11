package bd.khaodao;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

final class BearerSessionFilter extends OncePerRequestFilter {
    private final SessionRepository sessions;

    BearerSessionFilter(SessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (request.getContentLengthLong() > 3_000_000) {
            response.setStatus(413);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Request too large. Maximum 3 MB.\"}");
            return;
        }
        if (request.getRequestURI().startsWith("/api/")) {
            response.setHeader("Cache-Control", "no-store");
        }
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ") && authorization.length() < 200) {
            sessions.authenticatedUser(SessionTokens.hash(authorization.substring(7)), System.currentTimeMillis())
                    .ifPresent(user -> SecurityContextHolder.getContext().setAuthentication(
                            new UsernamePasswordAuthenticationToken(user.get("username"), null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + user.get("role"))))));
        }
        chain.doFilter(request, response);
    }
}
