package bd.khaodao;

import org.springframework.stereotype.Component;

@Component
class MatchingCycle {
    private final MatchingService matching;
    private final IdentityService identity;

    MatchingCycle(MatchingService matching, IdentityService identity) {
        this.matching = matching;
        this.identity = identity;
    }

    void run() {
        matching.match();
        identity.cleanup();
    }
}
