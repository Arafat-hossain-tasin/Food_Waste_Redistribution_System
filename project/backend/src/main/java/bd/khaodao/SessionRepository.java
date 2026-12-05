package bd.khaodao;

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
}
