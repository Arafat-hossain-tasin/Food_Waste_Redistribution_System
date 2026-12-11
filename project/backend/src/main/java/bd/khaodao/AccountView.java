package bd.khaodao;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class AccountView {
    private final ObjectMapper json;

    AccountView(ObjectMapper json) {
        this.json = json;
    }

    Map<String, Object> from(Map<String, Object> account, boolean includeProof) {
        var result = new LinkedHashMap<String, Object>();
        for (String key : List.of("username", "name", "role", "phone", "address", "reason", "vehicle", "verified", "rejected")) {
            result.put(key, account.get(key));
        }
        result.put("regNo", account.get("reg_no"));
        if (includeProof && account.get("proof") != null) {
            try {
                result.put("proof", json.readValue(account.get("proof").toString(), new TypeReference<Map<String, Object>>() {}));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException(e);
            }
        }
        return result;
    }
}
