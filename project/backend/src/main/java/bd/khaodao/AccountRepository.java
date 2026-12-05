package bd.khaodao;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import static bd.khaodao.RescueSupport.fail;

@Repository
class AccountRepository {

    private final JdbcTemplate db;

    AccountRepository(JdbcTemplate db) {
        this.db = db;
    }

    Optional<Map<String, Object>> find(String username) {
        return db.queryForList("SELECT * FROM app_users WHERE username=?", username).stream().findFirst();
    }

    Map<String, Object> require(String username) {
        return find(username).orElseThrow(() -> fail(404, "Record not found."));
    }

    List<Map<String, Object>> allByUsername() {
        return db.queryForList("SELECT * FROM app_users ORDER BY username");
    }

    void insert(RegistrationForm form, String passwordHash) {
        db.update("""
                INSERT INTO app_users
                (username,password_hash,name,role,phone,reg_no,address,reason,vehicle,proof,verified,rejected)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,FALSE)
                """, form.username(), passwordHash, form.name(), form.role(), form.phone(),
                form.regNo(), form.address(), form.reason(), form.vehicle(), form.proof(), form.verified());
    }

    void review(String username, boolean verified, boolean rejected) {
        db.update("UPDATE app_users SET verified=?,rejected=? WHERE username=?", verified, rejected, username);
    }

    boolean hasAdmin() {
        return db.queryForObject("SELECT COUNT(*) FROM app_users WHERE role='ADMIN'", Integer.class) > 0;
    }

    void insertAdmin(String username, String passwordHash) {
        db.update("""
                INSERT INTO app_users(username,password_hash,name,role,phone,verified,rejected)
                VALUES (?,?,?,'ADMIN','',TRUE,FALSE)
                """, username, passwordHash, "Administrator");
    }
}
