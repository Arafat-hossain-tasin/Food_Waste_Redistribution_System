package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class AccountReviewController {
    private final IdentityService service;

    AccountReviewController(IdentityService service) {
        this.service = service;
    }

    @GetMapping("/users") Object users(Principal p) { return service.users(p.getName()); }
    @PostMapping("/users/{username}/{action:verify|reject}") Object review(Principal p,@PathVariable String username,@PathVariable String action) { return service.review(p.getName(),username,action); }
}
