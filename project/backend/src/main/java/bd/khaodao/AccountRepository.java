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
}
