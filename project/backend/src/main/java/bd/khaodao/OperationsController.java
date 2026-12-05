package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
import static bd.khaodao.RescueSupport.role;

@RestController
@RequestMapping("/api")
class OperationsController {
    private final Rescue service;

    OperationsController(Rescue service) {
        this.service = service;
    }

    @PostMapping("/match") Object match(Principal p) { role(service.user(p.getName()),"ADMIN"); return Map.of("allocated",service.match()); }
    @GetMapping("/report") Object report(Principal p) { return service.report(p.getName()); }
}
