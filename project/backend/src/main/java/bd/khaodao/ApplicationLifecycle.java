package bd.khaodao;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class ApplicationLifecycle implements ApplicationRunner {
    private final IdentityService identity;
    private final MatchingCycle cycle;

    ApplicationLifecycle(IdentityService identity, MatchingCycle cycle) {
        this.identity = identity;
        this.cycle = cycle;
    }

    @Override
    public void run(ApplicationArguments args) {
        identity.seedAdmin();
    }

    @Scheduled(fixedDelay = 30_000, initialDelay = 30_000)
    public void allocateAndCleanUp() {
        cycle.run();
    }
}
