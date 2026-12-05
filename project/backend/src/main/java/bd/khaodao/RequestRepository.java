package bd.khaodao;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import static bd.khaodao.RescueSupport.one;

@Repository
class RequestRepository {
    private final JdbcTemplate db;

    RequestRepository(JdbcTemplate db) {
        this.db = db;
    }

    Map<String, Object> find(long requestId) {
        return one(db, "SELECT * FROM food_requests WHERE id = ?", requestId);
    }

    List<Map<String, Object>> all() {
        return db.queryForList("SELECT * FROM food_requests ORDER BY id");
    }
}
