package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class SessionController {
    private final Rescue service;

    SessionController(Rescue service) {
        this.service = service;
    }

    @PostMapping("/register") Object register(@RequestBody Map<String,Object> b) { return service.register(b); }
    @PostMapping("/login") Object login(@RequestBody Map<String,Object> b) { return service.login(b); }
    @PostMapping("/logout") Object logout(@RequestHeader("Authorization") String auth) { service.logout(auth.substring(7)); return Map.of("ok",true); }
    @GetMapping("/me") Object me(Principal p) { return service.userView(service.user(p.getName()), false); }
}
