package bd.khaodao;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class RequestInputTest {
    @Test
    void pickupIsTheDefaultAndCategoryIsNormalized() {
        var input = RequestInput.read(Map.of("quantity", "2.5", "category", " Rice "));
        assertEquals(2.5, input.quantity());
        assertEquals("PICKUP", input.mode());
        assertEquals("rice", input.category());
        assertNull(input.donationId());
        assertNull(input.dropLatitude());
        assertEquals("", input.dropAddress());
    }

    @Test
    void deliveryKeepsRequiredCoordinatesAndIgnoresCategoryForSelectedDonation() {
        var input = RequestInput.read(Map.of(
            "quantity", 2, "mode", "DELIVERY", "donationId", 4,
            "dropLat", 23.81, "dropLng", 90.43, "dropAddress", " Dhaka "
        ));
        assertEquals(4L, input.donationId());
        assertNull(input.category());
        assertEquals(23.81, input.dropLatitude());
        assertEquals(90.43, input.dropLongitude());
        assertEquals("Dhaka", input.dropAddress());
    }

    @Test
    void deliveryWithoutDonationIsRejectedAfterValidatingDestination() {
        var error = assertThrows(ResponseStatusException.class, () -> RequestInput.read(Map.of(
            "quantity", 1, "mode", "DELIVERY", "dropLat", 23.81,
            "dropLng", 90.43, "dropAddress", "Dhaka"
        )));
        assertEquals(400, error.getStatusCode().value());
        assertEquals("Select a donation before requesting delivery.", error.getReason());
    }
}
