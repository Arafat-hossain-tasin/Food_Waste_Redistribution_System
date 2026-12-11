package bd.khaodao;

import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import static bd.khaodao.RescueSupport.one;

@Repository
class RequestRepository {
    private final JdbcTemplate db;

    RequestRepository(JdbcTemplate db) {
        this.db = db;
    }

    FoodRequest find(long requestId) {
        return FoodRequest.from(one(db, "SELECT * FROM food_requests WHERE id = ?", requestId));
    }

    List<FoodRequest> all() {
        return db.queryForList("SELECT * FROM food_requests ORDER BY id").stream().map(FoodRequest::from).toList();
    }

    FoodRequest insert(NewFoodRequest request) {
        db.update("""
            INSERT INTO food_requests(receiver, donation_id, category, quantity, status, mode,
                                      drop_lat, drop_lng, drop_address, fee, fee_payer)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """, request.receiver(), request.donationId(), request.category(), request.quantity(),
            request.status(), request.mode(), request.dropLatitude(), request.dropLongitude(),
            request.dropAddress(), request.fee(), request.feePayer());
        return FoodRequest.from(one(db, "SELECT * FROM food_requests WHERE receiver = ? ORDER BY id DESC LIMIT 1",
            request.receiver()));
    }

    void assignRider(long requestId, String rider) {
        db.update("UPDATE food_requests SET rider = ? WHERE id = ?", rider, requestId);
    }

    void updateStatus(long requestId, String status) {
        db.update("UPDATE food_requests SET status = ? WHERE id = ?", status, requestId);
    }

    void updateLocation(long requestId, double latitude, double longitude) {
        db.update("UPDATE food_requests SET rider_lat = ?, rider_lng = ? WHERE id = ?", latitude, longitude,
            requestId);
    }
}
