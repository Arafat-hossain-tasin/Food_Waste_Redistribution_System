package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class RequestController {
    private final Rescue service;

    RequestController(Rescue service) {
        this.service = service;
    }

    @GetMapping("/requests") Object requests(Principal p) { return service.requests(p.getName()); }
    @PostMapping("/requests") Object order(Principal p,@RequestBody Map<String,Object> b) { return service.order(p.getName(),b); }
}
