package bd.khaodao;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DonationViewTest {
    private static final long NOW = 20_000_000L;

    private Map<String, Object> row(long expiry, double quantity) {
        return Map.ofEntries(
                Map.entry("id", 23L), Map.entry("donor", "cafeteria"),
                Map.entry("name", "Rice"), Map.entry("category", "rice"),
                Map.entry("quantity", quantity), Map.entry("total_qty", 5.0),
                Map.entry("unit", "kg"), Map.entry("location", "Dhaka"),
                Map.entry("lat", 23.78), Map.entry("lng", 90.4),
                Map.entry("expiry_at", expiry), Map.entry("covers_delivery", true));
    }

    @Test
    void preservesTheFrontendFieldNamesAndValues() {
        var view = DonationView.from(row(NOW + 8_000_000L, 2.0), "Campus Cafeteria", NOW);

        assertEquals(Set.of("id", "donor", "name", "category", "quantity", "unit",
                "location", "lat", "lng", "donorName", "expiryAt", "coversDelivery",
                "originalQty", "status", "urgency"), view.keySet());
        assertEquals("Campus Cafeteria", view.get("donorName"));
        assertEquals(5.0, view.get("originalQty"));
        assertEquals(NOW + 8_000_000L, view.get("expiryAt"));
        assertEquals(true, view.get("coversDelivery"));
        assertEquals("AVAILABLE", view.get("status"));
        assertEquals("NORMAL", view.get("urgency"));
    }

    @Test
    void distinguishesExpiredAllocatedAndUrgentStock() {
        assertEquals("EXPIRED", DonationView.from(row(NOW, 0.0), "Donor", NOW).get("status"));
        assertEquals("ALLOCATED", DonationView.from(row(NOW + 1, 0.0), "Donor", NOW).get("status"));
        assertEquals("HIGH", DonationView.from(row(NOW + 7_199_999L, 1.0), "Donor", NOW).get("urgency"));
        assertEquals("NORMAL", DonationView.from(row(NOW + 7_200_000L, 1.0), "Donor", NOW).get("urgency"));
    }
}
