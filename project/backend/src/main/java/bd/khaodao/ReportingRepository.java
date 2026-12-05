package bd.khaodao;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class ReportingRepository {
    private final JdbcTemplate db;

    ReportingRepository(JdbcTemplate db) {
        this.db = db;
    }

    Map<String, Object> counts() {
        var report = new LinkedHashMap<String, Object>();
        report.put("donations", db.queryForObject("SELECT COUNT(*) FROM donations WHERE deleted=FALSE", Long.class));
        report.put("requests", db.queryForObject("SELECT COUNT(*) FROM food_requests", Long.class));
        report.put("users", db.queryForObject("SELECT COUNT(*) FROM app_users", Long.class));
        report.put("unverified", db.queryForObject("SELECT COUNT(*) FROM app_users WHERE verified=FALSE AND rejected=FALSE", Long.class));
        return report;
    }
}
