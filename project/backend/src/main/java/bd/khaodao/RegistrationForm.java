package bd.khaodao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static bd.khaodao.RescueSupport.fail;
import static bd.khaodao.RescueSupport.text;

record RegistrationForm(String username, String password, String role, String phone,
                        String name, String regNo, String address, String reason, String vehicle,
                        String proof, boolean verified) {
    static RegistrationForm read(Map<String, Object> body, ObjectMapper json) {
        String username = text(body, "username", 40, true).toLowerCase(Locale.ROOT);
        String password = text(body, "password", 72, true);
        String role = text(body, "role", 20, true);
        if (!username.matches("[a-z0-9_.-]{3,40}")) {
            throw fail(400, "Username must contain 3-40 letters, numbers, dots, underscores or hyphens.");
        }
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw fail(400, "Password must be at least 8 characters and at most 72 bytes.");
        }
        if (!List.of("DONOR", "NGO", "INDIVIDUAL", "RIDER").contains(role)) {
            throw fail(400, "Invalid account role.");
        }
        String phone = text(body, "phone", 20, true);
        if (!phone.matches("(?:\\+?88)?01[3-9][0-9]{8}")) {
            throw fail(400, "Enter a valid Bangladesh mobile number.");
        }
        String proof = encodeProof(body.get("proof"), json);
        return new RegistrationForm(username, password, role, phone, text(body, "name", 120, true),
                text(body, "regNo", 160, role.equals("NGO")), text(body, "address", 500, role.equals("INDIVIDUAL")),
                text(body, "reason", 2000, role.equals("INDIVIDUAL")), text(body, "vehicle", 40, role.equals("RIDER")),
                proof, role.equals("DONOR"));
    }

    private static String encodeProof(Object rawProof, ObjectMapper json) {
        if (!(rawProof instanceof Map<?, ?> proof)) {
            return null;
        }
        String url = Objects.toString(proof.get("url"), "");
        if (!url.matches("data:(image/(jpeg|png|webp)|video/(mp4|webm));base64,[A-Za-z0-9+/=]+")
                || url.length() > 2_800_000) {
            throw fail(400, "Proof must be an image or MP4/WebM video below 2 MB.");
        }
        String type = url.startsWith("data:image/") ? "image" : "video";
        try {
            Base64.getDecoder().decode(url.substring(url.indexOf(',') + 1));
            return json.writeValueAsString(Map.of("type", type, "url", url));
        } catch (IllegalArgumentException | JsonProcessingException e) {
            throw fail(400, "Invalid proof file.");
        }
    }
}
