package bd.khaodao;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static bd.khaodao.RescueSupport.fail;
import static bd.khaodao.RescueSupport.role;
import static bd.khaodao.RescueSupport.str;
import static bd.khaodao.RescueSupport.text;

@Service
class IdentityService {

    private final AccountRepository accounts;
    private final AccountView views;
    private final ObjectMapper json;
    private final BCryptPasswordEncoder passwords;

    private final SessionRepository sessions;
    private final LoginAttempts loginAttempts = new LoginAttempts();
    private final SecureRandom random = new SecureRandom();
    private final String admin;
    private final String adminPassword;

    IdentityService(AccountRepository accounts, ObjectMapper json, BCryptPasswordEncoder passwords,
                    SessionRepository sessions, @Value("${app.admin.username}") String admin,
                    @Value("${app.admin.password}") String adminPassword) {
        this.accounts = accounts;
        this.views = new AccountView(json);
        this.json = json;
        this.passwords = passwords;
        this.sessions = sessions;
        this.admin = admin;
        this.adminPassword = adminPassword;
    }

    Map<String, Object> user(String username) {
        return accounts.require(username);
    }

    Map<String, Object> userView(Map<String, Object> user, boolean includeProof) {
        return views.from(user, includeProof);
    }

    Map<String, Object> me(String actor) {
        return userView(user(actor), false);
    }

    List<Map<String, Object>> users(String actor) {
        role(user(actor), "ADMIN");
        return accounts.allByUsername().stream().map(account -> userView(account, true)).toList();
    }

    @Transactional
    public Map<String, Object> register(Map<String, Object> body) {
        var form = RegistrationForm.read(body, json);
        accounts.insert(form, passwords.encode(form.password()));
        return Map.of("ok", true);
    }

    @Transactional
    public Map<String, Object> login(Map<String, Object> body) {
        String username = text(body, "username", 40, true).toLowerCase(Locale.ROOT);
        String password = text(body, "password", 72, true);
        loginAttempts.record(username);
        var account = accounts.find(username).orElse(null);
        if (account == null || !passwords.matches(password, str(account, "password_hash"))) {
            throw fail(401, "Incorrect username or password.");
        }
        byte[] randomBytes = new byte[32];
        random.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
        sessions.insert(SessionTokens.hash(token), username, System.currentTimeMillis() + 86_400_000L);
        var response = userView(account, false);
        response.put("token", token);
        return response;
    }

    public void logout(String token) {
        sessions.delete(SessionTokens.hash(token));
    }

    public void cleanup() {
        sessions.deleteExpired(System.currentTimeMillis());
    }

    @Transactional
    public Map<String, Object> review(String actor, String username, String action) {
        role(user(actor), "ADMIN");
        if (str(user(username), "role").equals("ADMIN")) {
            throw fail(400, "Cannot review an admin.");
        }
        accounts.review(username, action.equals("verify"), action.equals("reject"));
        return Map.of("ok", true);
    }

    void seedAdmin() {
        if (accounts.hasAdmin()) {
            return;
        }
        if (adminPassword.length() < 12 || adminPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Set ADMIN_PASSWORD to a unique password of 12-72 bytes before starting.");
        }
        if (!admin.matches("[a-zA-Z0-9_.-]{3,40}")) {
            throw new IllegalStateException("Invalid ADMIN_USERNAME");
        }
        accounts.insertAdmin(admin, passwords.encode(adminPassword));
    }
}
