package com.dev.auth_server.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;

import jakarta.servlet.http.HttpSession;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class ReuseDetectingAuthorizationService implements OAuth2AuthorizationService {

    private static final String USED_RT_PREFIX = "auth:used_rt:";
    private static final String REVOKED_SID_PREFIX = "auth:revoked_sid:";
    private static final Duration USED_RT_TTL = Duration.ofDays(2); // same as refresh token lifetime
    private static final Duration REVOKED_SID_TTL = Duration.ofMinutes(16); // access token life + 60s

    private final OAuth2AuthorizationService delegate; // the MySQL-backed service
    private final StringRedisTemplate redis;
    private final LoginSessionRegistry loginSessions;

    public ReuseDetectingAuthorizationService(OAuth2AuthorizationService delegate, StringRedisTemplate redis,
            LoginSessionRegistry loginSessions) {
        this.delegate = delegate;
        this.redis = redis;
        this.loginSessions = loginSessions;
    }

    @Override
    public void save(OAuth2Authorization authorization) {
        OAuth2Authorization existing = delegate.findById(authorization.getId());

        if (existing == null) {
            // NEW session (sid): created at /oauth2/authorize, inside the browser's own request.
            // Remember which login session (9000 cookie) created it, so revokeSession can end it.
            linkToCurrentLoginSession(authorization.getId());
        } else if (existing.getRefreshToken() != null
                && authorization.getRefreshToken() != null) {

            String oldValue = existing.getRefreshToken().getToken().getTokenValue();
            String newValue = authorization.getRefreshToken().getToken().getTokenValue();

            if (!oldValue.equals(newValue)) {
                // old token was just replaced (rotation): remember its hash -> session id
                redis.opsForValue().set(USED_RT_PREFIX + sha256Hex(oldValue),
                        authorization.getId(), USED_RT_TTL);
            }
        }

        delegate.save(authorization);
    }

    @Override
    public void remove(OAuth2Authorization authorization) {
        delegate.remove(authorization);
    }

    @Override
    public OAuth2Authorization findById(String id) {
        return delegate.findById(id);
    }

    @Override
    public OAuth2Authorization findByToken(String token, OAuth2TokenType tokenType) {
        OAuth2Authorization found = delegate.findByToken(token, tokenType);

        // Spring no longer knows this refresh token. If we saw it before (consumed by a
        // rotation), someone is replaying it: revoke the whole session.
        if (found == null && OAuth2TokenType.REFRESH_TOKEN.equals(tokenType)) {
            String sid = redis.opsForValue().get(USED_RT_PREFIX + sha256Hex(token));
            if (sid != null) {
                revokeSession(sid);
            }
        }
        return found;
    }

    public void revokeSession(String sid) {
        // 1. Mark the session as revoked, so any access token that belongs to it is rejected
        // by the gateway. Lives as long as an access token could.
        redis.opsForValue().set(REVOKED_SID_PREFIX + sid, "1", REVOKED_SID_TTL);

        // 2. Delete the authorization from MySQL, so its refresh token can never be used again.
        OAuth2Authorization authorization = delegate.findById(sid);
        if (authorization != null) {
            delegate.remove(authorization);
        }

        // 3. End the auth server login session (9000 cookie) that created this sid,
        // so the next Sign In must show the password page - even after a replay attack.
        loginSessions.endLoginSession(sid);
    }

    private void linkToCurrentLoginSession(String sid) {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttributes) {
            HttpSession session = servletAttributes.getRequest().getSession(false);
            if (session != null) {
                loginSessions.link(sid, session.getId());
            }
        }
    }

    private static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}