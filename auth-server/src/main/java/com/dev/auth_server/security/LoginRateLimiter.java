package com.dev.auth_server.security;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

// Counts failed logins per email in Redis. The key's TTL is both the counting window
// and the lockout time: after MAX_FAILURES the email stays blocked until the key expires.
@Component
public class LoginRateLimiter {

    private static final String PREFIX = "auth:login_fail:";
    private static final int MAX_FAILURES = 5;
    private static final Duration WINDOW = Duration.ofMinutes(5);

    private final StringRedisTemplate redis;

    public LoginRateLimiter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public boolean isBlocked(String email) {
        String count = redis.opsForValue().get(key(email));
        return count != null && Integer.parseInt(count) >= MAX_FAILURES;
    }

    public void recordFailure(String email) {
        Long count = redis.opsForValue().increment(key(email));
        // start the window on the first failure; restart it when the limit is hit (= lockout starts now)
        if (count != null && (count == 1 || count == MAX_FAILURES)) {
            redis.expire(key(email), WINDOW);
        }
    }

    public void reset(String email) {
        redis.delete(key(email));
    }

    private static String key(String email) {
        return PREFIX + (email == null ? "" : email.trim().toLowerCase());
    }
}