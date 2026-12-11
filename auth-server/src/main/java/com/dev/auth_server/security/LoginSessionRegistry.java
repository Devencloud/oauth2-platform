package com.dev.auth_server.security;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionIdListener;
import jakarta.servlet.http.HttpSessionListener;

import org.springframework.stereotype.Component;

// Tracks the auth server's login sessions (the 9000 cookie) so revokeSession can end the one
// that created a given sid - even when the revocation is triggered by someone else (replay attack).
// Spring Boot registers this listener automatically because it is a bean.
@Component
public class LoginSessionRegistry implements HttpSessionListener, HttpSessionIdListener {

    private final Map<String, HttpSession> sessions = new ConcurrentHashMap<>();   // login session id -> session
    private final Map<String, String> sidToSession = new ConcurrentHashMap<>();    // sid -> login session id

    @Override
    public void sessionCreated(HttpSessionEvent event) {
        sessions.put(event.getSession().getId(), event.getSession());
    }

    // Spring Security changes the session id at login (session fixation protection)
    @Override
    public void sessionIdChanged(HttpSessionEvent event, String oldSessionId) {
        String newSessionId = event.getSession().getId();
        sessions.remove(oldSessionId);
        sessions.put(newSessionId, event.getSession());
        sidToSession.replaceAll((sid, id) -> id.equals(oldSessionId) ? newSessionId : id);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent event) {
        String id = event.getSession().getId();
        sessions.remove(id);
        sidToSession.values().removeIf(id::equals);
    }

    // called when a new sid is created inside a browser's login request
    public void link(String sid, String loginSessionId) {
        sidToSession.put(sid, loginSessionId);
    }

    // ends the login session that created this sid; next Sign In must show the password page
    public void endLoginSession(String sid) {
        String loginSessionId = sidToSession.remove(sid);
        if (loginSessionId == null) {
            return;
        }
        HttpSession session = sessions.remove(loginSessionId);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException alreadyInvalidated) {
                // logout may have ended it already - nothing to do
            }
        }
    }
}