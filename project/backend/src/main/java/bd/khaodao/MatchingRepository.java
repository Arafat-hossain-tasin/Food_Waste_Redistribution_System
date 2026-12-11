package bd.khaodao;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class MatchingRepository {
    private final JdbcTemplate db;

    MatchingRepository(JdbcTemplate db) {
        this.db = db;
    }

    private static final String PENDING = """
        SELECT r.id,r.category,r.quantity FROM food_requests r
        JOIN app_users u ON u.username=r.receiver
        WHERE r.status='PENDING' AND u.verified=TRUE AND u.rejected=FALSE
        ORDER BY r.id
        """;

    List<PendingFoodRequest> pending() {
        return db.query(PENDING, (row, index) -> new PendingFoodRequest(
            row.getLong("id"), row.getString("category"), row.getDouble("quantity")));
    }

    void allocate(long requestId, long donationId) {
        db.update("UPDATE food_requests SET donation_id=?,status='ALLOCATED' WHERE id=?", donationId, requestId);
    }
}
