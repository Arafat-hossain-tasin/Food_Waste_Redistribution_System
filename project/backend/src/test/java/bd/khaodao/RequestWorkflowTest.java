package bd.khaodao;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:rupom-requests;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
    "app.admin.password=test-admin-password-123"
})
class RequestWorkflowTest {
    @Autowired RequestService requests;
    @Autowired JdbcTemplate db;
    long donation;

    @BeforeEach
    void seed() {
        db.update("DELETE FROM food_requests");
        db.update("DELETE FROM donations");
        db.update("DELETE FROM app_users WHERE role <> 'ADMIN'");
        user("grower", "DONOR", true);
        user("family", "INDIVIDUAL", true);
        user("other-family", "INDIVIDUAL", true);
        user("courier", "RIDER", true);
        user("unverified-rider", "RIDER", false);
        db.update("""
            INSERT INTO donations(donor, name, category, quantity, total_qty, unit, location,
                                  lat, lng, expiry_at, covers_delivery)
            VALUES ('grower', 'Rice', 'rice', 10, 10, 'kg', 'Pickup spot', 23.78, 90.40, ?, TRUE)
            """, System.currentTimeMillis() + 3_600_000);
        donation = db.queryForObject("SELECT id FROM donations", Long.class);
    }

    @Test
    void deliveryListingTrackingAndCompletionPreserveTheResponseContract() {
        var order = requests.order("family", Map.of(
            "donationId", donation, "quantity", 3, "mode", "DELIVERY",
            "dropLat", 23.81, "dropLng", 90.42, "dropAddress", "House 12"
        ));
        long request = ((Number) order.get("id")).longValue();
        assertEquals("family", order.get("ngo"));
        assertEquals("Rice", order.get("matchedFood"));
        assertEquals("DONOR", order.get("feePayer"));
        assertEquals(1, requests.requests("courier").size());
        assertEquals(List.of(), requests.requests("unverified-rider"));
        var privateOrder = assertThrows(ResponseStatusException.class,
            () -> requests.track("other-family", request));
        assertEquals(403, privateOrder.getStatusCode().value());

        requests.action("courier", request, "accept", Map.of());
        requests.action("courier", request, "pickup", Map.of());
        requests.action("courier", request, "location", Map.of("lat", 23.80, "lng", 90.41));

        var tracked = requests.track("family", request);
        assertEquals("ON_THE_WAY", tracked.get("status"));
        assertEquals(Map.of("lat", 23.78, "lng", 90.40, "address", "Pickup spot"), tracked.get("pick"));
        assertEquals(Map.of("lat", 23.81, "lng", 90.42, "address", "House 12"), tracked.get("drop"));
        var rider = (Map<?, ?>) tracked.get("rider");
        assertEquals("courier", rider.get("name"));
        assertEquals(23.80, rider.get("lat"));
        assertTrue(((Number) tracked.get("etaMin")).longValue() >= 1);

        requests.action("courier", request, "complete", Map.of());
        assertEquals("COMPLETED", requests.track("grower", request).get("status"));
        assertEquals(7.0, stock());
    }

    @Test
    void pickupCancellationRestoresStockExactlyOnce() {
        var order = requests.order("family", Map.of("donationId", donation, "quantity", 4));
        long request = ((Number) order.get("id")).longValue();
        assertEquals("PICKUP", order.get("mode"));
        assertEquals(6.0, stock());
        requests.action("family", request, "cancel", Map.of());
        assertEquals(10.0, stock());
        var repeated = assertThrows(ResponseStatusException.class,
            () -> requests.action("family", request, "cancel", Map.of()));
        assertEquals(409, repeated.getStatusCode().value());
        assertEquals(10.0, stock());
    }

    @Test
    void pendingOrderHasNoPickupAndParticipantSeesWaitingStatus() {
        var order = requests.order("family", Map.of("category", "other-food", "quantity", 1));
        long request = ((Number) order.get("id")).longValue();
        assertEquals("PENDING", order.get("status"));
        assertFalse(order.containsKey("pickAddress"));
        var error = assertThrows(ResponseStatusException.class, () -> requests.track("family", request));
        assertEquals(409, error.getStatusCode().value());
    }

    private void user(String username, String role, boolean verified) {
        db.update("""
            INSERT INTO app_users(username, password_hash, name, role, phone, verified)
            VALUES (?, 'unused-test-password-hash', ?, ?, '01712345678', ?)
            """, username, username, role, verified);
    }

    private double stock() {
        return db.queryForObject("SELECT quantity FROM donations WHERE id = ?", Double.class, donation);
    }
}
