package bd.khaodao;

import java.util.HashMap;
import java.util.Map;

import static bd.khaodao.RescueSupport.fail;

final class LoginAttempts {
    private static final long WINDOW_MILLIS = 60_000;
    private static final int MAX_USERNAMES = 10_000;
    private static final int MAX_ATTEMPTS = 10;
    private final Map<String, Window> windows = new HashMap<>();

    synchronized void record(String username) {
        long now = System.currentTimeMillis();
        windows.entrySet().removeIf(entry -> entry.getValue().startedAt() < now - WINDOW_MILLIS);
        if (windows.size() > MAX_USERNAMES) {
            throw fail(429, "Too many login attempts. Try again in a minute.");
        }
        Window window = windows.getOrDefault(username, new Window(now, 0));
        long attempts = window.attempts() + 1;
        windows.put(username, new Window(window.startedAt(), attempts));
        if (attempts > MAX_ATTEMPTS) {
            throw fail(429, "Too many login attempts. Try again in a minute.");
        }
    }

    private record Window(long startedAt, long attempts) {
    }
}
