package bd.khaodao;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import static bd.khaodao.RescueSupport.fail;
import static bd.khaodao.RescueSupport.one;
import static bd.khaodao.RescueSupport.yes;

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

    void reserve(Map<String, Object> row, double quantity) {
        var stock = DonationStock.from(row);
        if (yes(row, "deleted") || stock.expired(System.currentTimeMillis()) || stock.quantity() < quantity) {
            throw fail(409, "This food is expired or the requested quantity is no longer available.");
        }
        db.update("UPDATE donations SET quantity=quantity-? WHERE id=?", quantity, row.get("id"));
    }

    void restore(long donationId, double quantity) {
        db.update("UPDATE donations SET quantity=quantity+? WHERE id=?", quantity, donationId);
    }
}
