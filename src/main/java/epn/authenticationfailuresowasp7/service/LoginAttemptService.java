package epn.authenticationfailuresowasp7.service;

public interface LoginAttemptService {

    boolean isRateLimited(String clientIp);

    void recordRequest(String clientIp);

    boolean isLocked(String username, String clientIp);

    void recordFailedAttempt(String username, String clientIp);

    void recordSuccessfulLogin(String username, String clientIp);
}