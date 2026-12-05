package bd.khaodao;

import java.util.List;
import java.util.Map;
import java.util.Optional;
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

    Optional<Map<String, Object>> earliestAvailable(Object category, Object quantity, long now) {
        return db.queryForList("""
                SELECT * FROM donations
                WHERE deleted=FALSE AND category=? AND quantity>=? AND expiry_at>?
                ORDER BY expiry_at,id LIMIT 1
                """, category, quantity, now).stream().findFirst();
    }

    Map<String, Object> create(String actor, DonationInput input, long expiry) {
        db.update("""
                INSERT INTO donations(donor,name,category,quantity,total_qty,unit,location,lat,lng,expiry_at,covers_delivery)
                VALUES (?,?,?,?,?,?,?,?,?,?,?)
                """, actor, input.name(), input.category(), input.quantity(), input.quantity(),
                input.unit(), input.location(), input.lat(), input.lng(), expiry, input.coversDelivery());
        return one(db, "SELECT * FROM donations WHERE donor=? ORDER BY id DESC LIMIT 1", actor);
    }

    Map<String, Object> findActive(long donationId) {
        return one(db, "SELECT * FROM donations WHERE id=? AND deleted=FALSE", donationId);
    }

    void changeQuantity(long donationId, double previousQuantity, double quantity) {
        db.update("UPDATE donations SET quantity=?,total_qty=total_qty+? WHERE id=?",
                quantity, quantity - previousQuantity, donationId);
    }

    void softDelete(long donationId) {
        db.update("UPDATE donations SET deleted=TRUE WHERE id=?", donationId);
    }
}
