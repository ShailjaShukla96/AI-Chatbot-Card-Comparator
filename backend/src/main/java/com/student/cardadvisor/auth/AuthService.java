package com.student.cardadvisor.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Demo auth only, not production auth. One configured account. Tokens are opaque, kept in
 * memory, expire after 60 minutes (checked on every use), and are never stored elsewhere.
 * There is no refresh and no signup.
 */
@Service
public class AuthService implements InitializingBean {

    static final Duration TOKEN_TTL = Duration.ofMinutes(60);

    private final String demoUsername;
    private final String demoPassword;
    private final Clock clock = Clock.systemUTC();
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> tokenExpiry = new ConcurrentHashMap<>();

    public AuthService(
            @Value("${demo.username:}") String demoUsername,
            @Value("${demo.password:}") String demoPassword) {
        this.demoUsername = demoUsername;
        this.demoPassword = demoPassword;
    }

    @Override
    public void afterPropertiesSet() {
        if (demoUsername == null || demoUsername.isBlank()) {
            throw new IllegalStateException("DEMO_USERNAME is not set. Add it to .env (see .env.example).");
        }
        if (demoPassword == null || demoPassword.isBlank()) {
            throw new IllegalStateException("DEMO_PASSWORD is not set. Add it to .env (see .env.example).");
        }
    }

    /** Returns a new token when both values match the demo account. Never logs the password. */
    public Optional<String> login(String username, String password) {
        // Both comparisons always run, so timing does not reveal which field was wrong.
        boolean userOk = matches(demoUsername, username);
        boolean passOk = matches(demoPassword, password);
        if (!(userOk && passOk)) {
            return Optional.empty();
        }
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        tokenExpiry.put(token, clock.instant().plus(TOKEN_TTL));
        return Optional.of(token);
    }

    /** True only for a known, unexpired token. Expired tokens are removed. */
    public boolean isValidToken(String token) {
        Instant expiresAt = tokenExpiry.get(token);
        if (expiresAt == null) {
            return false;
        }
        if (!clock.instant().isBefore(expiresAt)) {
            tokenExpiry.remove(token);
            return false;
        }
        return true;
    }

    private static boolean matches(String expected, String actual) {
        return actual != null
                && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                        actual.getBytes(StandardCharsets.UTF_8));
    }
}
