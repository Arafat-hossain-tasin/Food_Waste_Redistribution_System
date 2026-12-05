package bd.khaodao;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
class Security {
    static String hash(String token) {
        return SessionTokens.hash(token);
    }

    @Bean BCryptPasswordEncoder passwords() { return new BCryptPasswordEncoder(12); }
    @Bean SecurityFilterChain chain(HttpSecurity http, JdbcTemplate db, @Value("${app.cors.origins}") String origins) throws Exception {
        var cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.asList(origins.split(",")));
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        var source = new UrlBasedCorsConfigurationSource(); source.registerCorsConfiguration("/**", cors);
        return http.csrf(c -> c.disable()).cors(c -> c.configurationSource(source))
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(a -> a.requestMatchers("/api/health", "/api/register", "/api/login").permitAll()
                .requestMatchers("/api/**").authenticated().anyRequest().permitAll())
            .exceptionHandling(e -> e.authenticationEntryPoint((req,res,x) -> {
                res.setStatus(401); res.setContentType("application/json"); res.getWriter().write("{\"message\":\"Please log in again.\"}");
            }))
            .headers(h -> h.contentTypeOptions(c -> {}).frameOptions(f -> f.deny()))
            .addFilterBefore(new OncePerRequestFilter() {
                @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws ServletException, IOException {
                    if(req.getContentLengthLong()>3_000_000) {
                        res.setStatus(413); res.setContentType("application/json"); res.getWriter().write("{\"message\":\"Request too large. Maximum 3 MB.\"}"); return;
                    }
                    if(req.getRequestURI().startsWith("/api/")) res.setHeader("Cache-Control","no-store");
                    String auth = req.getHeader("Authorization");
                    if (auth != null && auth.startsWith("Bearer ") && auth.length() < 200) {
                        var users = db.queryForList("SELECT u.username,u.role FROM sessions s JOIN app_users u ON u.username=s.username WHERE s.token_hash=? AND s.expires_at>?", hash(auth.substring(7)), System.currentTimeMillis());
                        if (!users.isEmpty()) {
                            var u = users.get(0);
                            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u.get("username"), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.get("role")))));
                        }
                    }
                    chain.doFilter(req,res);
                }
            }, UsernamePasswordAuthenticationFilter.class).build();
    }
}
