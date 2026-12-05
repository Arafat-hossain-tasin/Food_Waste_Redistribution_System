package bd.khaodao;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import static bd.khaodao.RescueSupport.one;

@Repository
class DonationRepository {
    private final JdbcTemplate db;

    DonationRepository(JdbcTemplate db) {
        this.db = db;
    }

    List<Map<String, Object>> listActive() {
        return db.queryForList("SELECT * FROM donations WHERE deleted=FALSE ORDER BY id");
    }

    Map<String, Object> find(long donationId) {
        return one(db, "SELECT * FROM donations WHERE id=?", donationId);
    }
}
