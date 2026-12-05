package bd.khaodao;

import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class SessionRepository {

    private final JdbcTemplate db;

    SessionRepository(JdbcTemplate db) {
        this.db = db;
    }

    void insert(String tokenHash, String username, long expiresAt) {
        db.update("INSERT INTO sessions(token_hash,username,expires_at) VALUES (?,?,?)",
                tokenHash, username, expiresAt);
    }

    void delete(String tokenHash) {
        db.update("DELETE FROM sessions WHERE token_hash=?", tokenHash);
    }

    void deleteExpired(long now) {
        db.update("DELETE FROM sessions WHERE expires_at<?", now);
    }

    Optional<Map<String, Object>> authenticatedUser(String tokenHash, long now) {
        return db.queryForList("""
                SELECT u.username,u.role FROM sessions s JOIN app_users u ON u.username=s.username
                WHERE s.token_hash=? AND s.expires_at>?
                """, tokenHash, now).stream().findFirst();
    }
}
