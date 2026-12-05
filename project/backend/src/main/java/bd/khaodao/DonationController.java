package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class DonationController {
    private final DonationService service;

    DonationController(DonationService service) {
        this.service = service;
    }

    @GetMapping("/donations") Object donations(Principal p,@RequestParam(defaultValue="0") int mine) { return service.donations(p.getName(),mine==1); }
    @PostMapping("/donations") Object donate(Principal p,@RequestBody Map<String,Object> b) { return service.donate(p.getName(),b); }
    @PutMapping("/donations/{id}") Object edit(Principal p,@PathVariable long id,@RequestBody Map<String,Object> b) { return service.edit(p.getName(),id,b,false); }
    @DeleteMapping("/donations/{id}") Object delete(Principal p,@PathVariable long id) { return service.edit(p.getName(),id,Map.of(),true); }
}
