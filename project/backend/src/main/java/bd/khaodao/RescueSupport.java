package bd.khaodao;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import org.springframework.http.HttpStatusCode;
import org.springframework.jdbc.core.JdbcTemplate;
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

    static String str(Map<String, Object> row, String key) {
        return Objects.toString(row.get(key), "");
    }

    static long id(Map<String, Object> row, String key) {
        return ((Number) row.get(key)).longValue();
    }

    static double num(Map<String, Object> row, String key) {
        return ((Number) row.get(key)).doubleValue();
    }

    static boolean yes(Map<String, Object> row, String key) {
        return Boolean.TRUE.equals(row.get(key));
    }

    static void role(Map<String, Object> user, String... roles) {
        if (!Arrays.asList(roles).contains(str(user, "role"))) {
            throw fail(403, "Your account cannot perform this action.");
        }
    }

    static void verified(Map<String, Object> user) {
        if (!yes(user, "verified") || yes(user, "rejected")) {
            throw fail(403, "Your account must be approved by an admin first.");
        }
    }

    static Map<String, Object> one(JdbcTemplate db, String sql, Object... args) {
        var rows = db.queryForList(sql, args);
        if (rows.isEmpty()) {
            throw fail(404, "Record not found.");
        }
        return rows.getFirst();
    }

    static Map<String, Object> user(JdbcTemplate db, String username) {
        return one(db, "SELECT * FROM app_users WHERE username=?", username);
    }

    static void lock(JdbcTemplate db) {
        db.queryForObject("SELECT id FROM inventory_lock WHERE id=1 FOR UPDATE", Integer.class);
    }
}
