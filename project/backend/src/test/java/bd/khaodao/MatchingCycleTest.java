package bd.khaodao;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class MatchingCycleTest {
    @Test void scheduledCycleMatchesBeforeExpiringSessions() {
        var matching = Mockito.mock(MatchingService.class);
        var identity = Mockito.mock(IdentityService.class);

        new MatchingCycle(matching, identity).run();

        var calls = Mockito.inOrder(matching, identity);
        calls.verify(matching).match();
        calls.verify(identity).cleanup();
        calls.verifyNoMoreInteractions();
    }
}
