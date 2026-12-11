package com.dev.auth_server.security;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

// Spring Security publishes these events by itself after every password check.
@Component
public class LoginAttemptListener {

    private final LoginRateLimiter limiter;

    public LoginAttemptListener(LoginRateLimiter limiter) {
        this.limiter = limiter;
    }

    // wrong password, or an email that doesn't exist (counted the same, so nothing leaks)
    @EventListener
    public void onFailure(AuthenticationFailureBadCredentialsEvent event) {
        limiter.recordFailure(String.valueOf(event.getAuthentication().getPrincipal()));
    }

    // a successful form login clears the counter
    @EventListener
    public void onSuccess(InteractiveAuthenticationSuccessEvent event) {
        limiter.reset(event.getAuthentication().getName());
    }
}