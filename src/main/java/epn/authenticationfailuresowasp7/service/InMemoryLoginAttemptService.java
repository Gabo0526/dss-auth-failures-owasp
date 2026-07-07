package epn.authenticationfailuresowasp7.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Profile("secure")
public class InMemoryLoginAttemptService implements LoginAttemptService {

    private static final int MAX_REQUESTS_PER_MINUTE = 19;
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(1);
    private static final Duration LOCK_DURATION = Duration.ofMinutes(10);

    private final Map<String, RequestWindow> requestWindows = new ConcurrentHashMap<>();
    private final Map<String, FailedLoginState> failedLogins = new ConcurrentHashMap<>();

    @Override
    public boolean isRateLimited(String clientIp) {
        RequestWindow window = requestWindows.get(clientIp);
        return window != null
                && window.windowStart.plus(WINDOW).isAfter(Instant.now())
                && window.requestCount >= MAX_REQUESTS_PER_MINUTE;
    }

    @Override
    public void recordRequest(String clientIp) {
        requestWindows.compute(clientIp, (key, currentWindow) -> {
            Instant now = Instant.now();
            if (currentWindow == null || currentWindow.windowStart.plus(WINDOW).isBefore(now)) {
                return new RequestWindow(now, 1);
            }
            currentWindow.requestCount++;
            return currentWindow;
        });
    }

    @Override
    public boolean isLocked(String username, String clientIp) {
        FailedLoginState state = failedLogins.get(buildKey(username, clientIp));
        if (state == null) {
            return false;
        }

        if (state.lockedUntil == null) {
            return false;
        }

        if (Instant.now().isAfter(state.lockedUntil)) {
            failedLogins.remove(buildKey(username, clientIp));
            return false;
        }

        return true;
    }

    @Override
    public void recordFailedAttempt(String username, String clientIp) {
        String key = buildKey(username, clientIp);
        failedLogins.compute(key, (ignored, currentState) -> {
            Instant now = Instant.now();
            FailedLoginState state = currentState == null ? new FailedLoginState(0, null) : currentState;

            if (state.lockedUntil != null && now.isBefore(state.lockedUntil)) {
                return state;
            }

            state.failedAttempts++;

            if (state.failedAttempts >= MAX_FAILED_ATTEMPTS) {
                // Corrección: bloqueo temporal después de 5 intentos fallidos.
                state.lockedUntil = now.plus(LOCK_DURATION);
            }

            return state;
        });
    }

    @Override
    public void recordSuccessfulLogin(String username, String clientIp) {
        // Corrección: si el login es correcto, se reinicia el contador de fallos para no bloquear usuarios legítimos.
        failedLogins.remove(buildKey(username, clientIp));
    }

    private String buildKey(String username, String clientIp) {
        return username.toLowerCase() + "|" + clientIp;
    }

    private static final class RequestWindow {
        private final Instant windowStart;
        private int requestCount;

        private RequestWindow(Instant windowStart, int requestCount) {
            this.windowStart = windowStart;
            this.requestCount = requestCount;
        }
    }

    private static final class FailedLoginState {
        private int failedAttempts;
        private Instant lockedUntil;

        private FailedLoginState(int failedAttempts, Instant lockedUntil) {
            this.failedAttempts = failedAttempts;
            this.lockedUntil = lockedUntil;
        }
    }
}