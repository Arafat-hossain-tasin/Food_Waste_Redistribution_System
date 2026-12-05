package bd.khaodao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegistrationFormTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void normalizesUsernameAndKeepsRoleSpecificFields() throws JsonProcessingException {
        var donor = RegistrationForm.read(details("DONOR"), json);
        assertEquals("food.donor", donor.username());
        assertEquals("01712345678", donor.phone());
        assertTrue(donor.verified());
        assertNull(donor.proof());

        var ngo = details("NGO");
        ngo.put("regNo", " NGO-15 ");
        ngo.put("proof", Map.of("type", "video", "url", "data:image/png;base64,YQ=="));
        var form = RegistrationForm.read(ngo, json);
        assertEquals("NGO-15", form.regNo());
        assertEquals(json.createObjectNode().put("type", "image").put("url", "data:image/png;base64,YQ=="),
                json.readTree(form.proof()));
        assertFalse(form.verified());
    }

    @Test
    void rejectsMissingRoleFieldsAndOutOfRangeCredentials() {
        assertBadRequest(details("NGO"), "Invalid regNo");
        assertBadRequest(details("INDIVIDUAL"), "Invalid address");
        assertBadRequest(details("RIDER"), "Invalid vehicle");
        assertBadRequest(details("ADMIN"), "Invalid account role");

        var donor = details("DONOR");
        donor.put("password", "প".repeat(25));
        assertBadRequest(donor, "Password must be at least 8 characters and at most 72 bytes.");
    }

    @Test
    void rejectsMalformedProofMimeTypesAndBase64() {
        var donor = details("DONOR");
        donor.put("proof", Map.of("url", "data:text/html;base64,YQ=="));
        assertBadRequest(donor, "Proof must be an image");
        donor.put("proof", Map.of("url", "data:image/png;base64,A"));
        assertBadRequest(donor, "Invalid proof file.");
    }

    private HashMap<String, Object> details(String role) {
        return new HashMap<>(Map.of(
                "username", " Food.Donor ", "password", "test-pass-123",
                "name", "Donor", "phone", "01712345678", "role", role));
    }

    private void assertBadRequest(Map<String, Object> payload, String reason) {
        var failure = assertThrows(ResponseStatusException.class, () -> RegistrationForm.read(payload, json));
        assertEquals(400, failure.getStatusCode().value());
        assertTrue(failure.getReason().startsWith(reason));
    }

}
