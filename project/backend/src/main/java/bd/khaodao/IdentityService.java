package bd.khaodao;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import static bd.khaodao.RescueSupport.role;

@Service
class IdentityService {

    private final AccountRepository accounts;
    private final AccountView views;
    private final ObjectMapper json;
    private final BCryptPasswordEncoder passwords;

    IdentityService(AccountRepository accounts, ObjectMapper json, BCryptPasswordEncoder passwords) {
        this.accounts = accounts;
        this.views = new AccountView(json);
        this.json = json;
        this.passwords = passwords;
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

    @Transactional
    public Map<String, Object> register(Map<String, Object> body) {
        var form = RegistrationForm.read(body, json);
        accounts.insert(form, passwords.encode(form.password()));
        return Map.of("ok", true);
    }
}
