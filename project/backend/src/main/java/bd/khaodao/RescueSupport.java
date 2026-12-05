package bd.khaodao;

import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

final class RescueSupport {
    private RescueSupport() {}


    static ResponseStatusException fail(int status, String message) {
        return new ResponseStatusException(HttpStatusCode.valueOf(status), message);
    }

    static String text(Map<String, Object> body, String key, int max, boolean required) {
        Object value = body.get(key);
        String text = value instanceof String string ? string.trim() : "";
        if ((required && text.isEmpty()) || text.length() > max) {
            throw fail(400, "Invalid " + key + " (maximum " + max + " characters).");
        }
        return text;
    }

    static double number(Map<String, Object> body, String key, double min, double max) {
        try {
            double value = Double.parseDouble(String.valueOf(body.get(key)));
            if (!Double.isFinite(value) || value < min || value > max) {
                throw new IllegalArgumentException();
            }
            return value;
        } catch (IllegalArgumentException ex) {
            throw fail(400, "Invalid " + key + ". Expected " + min + " to " + max + ".");
        }
    }
}
