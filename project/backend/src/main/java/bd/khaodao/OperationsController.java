package bd.khaodao;

import java.security.Principal;
import java.util.Map;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class OperationsController {
    private final MatchingService matching;
    private final ReportingService reporting;

    OperationsController(MatchingService matching, ReportingService reporting) {
        this.matching = matching;
        this.reporting = reporting;
    }

    @PostMapping("/match")
    Map<String, Object> match(Principal principal) {
        return Map.of("allocated", matching.matchAsAdmin(principal.getName()));
    }

    @GetMapping("/report")
    Map<String, Object> report(Principal principal) {
        return reporting.report(principal.getName());
    }
}
