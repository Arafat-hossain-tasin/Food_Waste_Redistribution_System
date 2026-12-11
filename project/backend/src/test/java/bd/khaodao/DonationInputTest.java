package bd.khaodao;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class DonationInputTest {
    private Map<String, Object> input() {
        return new HashMap<>(Map.of(
                "name", " Rice ", "category", " RiCe ", "quantity", "2.5",
                "unit", "kg", "location", " Dhaka ", "lat", 23.78,
                "lng", 90.4, "expiryHours", 2, "coversDelivery", true));
    }

    @Test
    void parsesTheExistingFormFields() {
        var donation = DonationInput.parse(input());
        assertEquals("Rice", donation.name());
        assertEquals("rice", donation.category());
        assertEquals("Dhaka", donation.location());
        assertEquals(2.5, donation.quantity());
        assertEquals(2.0, donation.expiryHours());
        assertTrue(donation.coversDelivery());
    }

    @Test
    void rejectsMissingLocationAndInvalidUnitsOrCoordinates() {
        var invalid = input();
        invalid.remove("location");
        invalid(invalid, "location");
        invalid = input();
        invalid.put("unit", "bag");
        invalid(invalid, "unit");
        invalid = input();
        invalid.put("lat", 91);
        invalid(invalid, "lat");
        invalid = input();
        invalid.put("quantity", "Infinity");
        invalid(invalid, "quantity");
    }

    private void invalid(Map<String, Object> input, String field) {
        var error = assertThrows(ResponseStatusException.class, () -> DonationInput.parse(input));
        assertEquals(400, error.getStatusCode().value());
        assertTrue(error.getReason().contains(field), error.getReason());
    }
}
