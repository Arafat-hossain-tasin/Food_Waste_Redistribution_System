package bd.khaodao;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:identity-module;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "app.admin.username=admin",
        "app.admin.password=test-admin-password-123"
})
@AutoConfigureMockMvc
class IdentityServiceTest {
    @Autowired IdentityService identity;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;

    @Test
    void loginStoresOnlyTokenHashAndLogoutRevokesAccess() throws Exception {
        identity.register(donor("session-user"));
        var login = identity.login(Map.of("username", "SESSION-USER", "password", "test-pass-123"));
        String token = (String) login.get("token");
        assertTrue(token.matches("[A-Za-z0-9_-]{43}"));
        assertEquals(Security.hash(token), db.queryForObject(
                "SELECT token_hash FROM sessions WHERE username=?", String.class, "session-user"));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.username").value("session-user"))
                .andExpect(jsonPath("$.password_hash").doesNotExist());

        identity.logout(token);
        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenCannotAuthenticateAndCleanupRemovesItsRow() throws Exception {
        identity.register(donor("expiry-user"));
        String token = (String) identity.login(Map.of("username", "expiry-user", "password", "test-pass-123")).get("token");
        db.update("UPDATE sessions SET expires_at=0 WHERE token_hash=?", Security.hash(token));

        mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
        identity.cleanup();
        assertEquals(0, db.queryForObject("SELECT COUNT(*) FROM sessions WHERE token_hash=?",
                Integer.class, Security.hash(token)));
    }

    @Test
    void accountProofIsPrivateAndReviewChangesApprovalFlags() {
        String url = "data:image/png;base64,YQ==";
        identity.register(Map.of("username", "proof-user", "password", "test-pass-123",
                "name", "Proof", "role", "NGO", "phone", "01712345678", "regNo", "NGO-44",
                "proof", Map.of("url", url)));
        assertFalse(identity.me("proof-user").containsKey("proof"));
        var denied = assertThrows(ResponseStatusException.class, () -> identity.users("proof-user"));
        assertEquals(403, denied.getStatusCode().value());

        var reviewView = identity.users("admin").stream()
                .filter(account -> account.get("username").equals("proof-user")).findFirst().orElseThrow();
        assertEquals(Map.of("type", "image", "url", url), reviewView.get("proof"));
        assertFalse(reviewView.containsKey("password_hash"));

        identity.review("admin", "proof-user", "verify");
        assertEquals(true, identity.me("proof-user").get("verified"));
        identity.review("admin", "proof-user", "reject");
        assertEquals(false, identity.me("proof-user").get("verified"));
        assertEquals(true, identity.me("proof-user").get("rejected"));
    }

    @Test
    void seededAdminIsNotDuplicated() {
        identity.seedAdmin();
        assertEquals(1, db.queryForObject("SELECT COUNT(*) FROM app_users WHERE role='ADMIN'", Integer.class));
    }

    private Map<String, Object> donor(String username) {
        return Map.of("username", username, "password", "test-pass-123", "name", "Donor",
                "role", "DONOR", "phone", "01712345678");
    }
}
