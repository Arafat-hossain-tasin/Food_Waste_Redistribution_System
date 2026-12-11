package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class RequestController {
    private final RequestService service;

    RequestController(RequestService service) {
        this.service = service;
    }

    @GetMapping("/requests") Object requests(Principal p) { return service.requests(p.getName()); }
    @PostMapping("/requests") Object order(Principal p,@RequestBody Map<String,Object> b) { return service.order(p.getName(),b); }
    @PostMapping("/requests/{id}/{action:accept|pickup|complete|cancel|location}") Object action(Principal p,@PathVariable long id,@PathVariable String action,@RequestBody(required=false) Map<String,Object> b) { return service.action(p.getName(),id,action,b==null?Map.of():b); }
    @GetMapping("/requests/{id}/track") Object track(Principal p,@PathVariable long id) { return service.track(p.getName(),id); }
}
