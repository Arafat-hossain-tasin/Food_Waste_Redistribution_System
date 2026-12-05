package bd.khaodao;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

import static bd.khaodao.RescueSupport.role;

@Service
class IdentityService {

    private final AccountRepository accounts;
    private final AccountView views;

    IdentityService(AccountRepository accounts, ObjectMapper json) {
        this.accounts = accounts;
        this.views = new AccountView(json);
    }

    Map<String, Object> user(String username) {
        return accounts.require(username);
    }

    Map<String, Object> userView(Map<String, Object> user, boolean includeProof) {
        return views.from(user, includeProof);
    }

    Map<String, Object> me(String actor) {
        return userView(user(actor), false);
    }

    List<Map<String, Object>> users(String actor) {
        role(user(actor), "ADMIN");
        return accounts.allByUsername().stream().map(account -> userView(account, true)).toList();
    }
}
