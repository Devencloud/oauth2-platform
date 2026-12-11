package com.dev.auth_server.user;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import com.dev.auth_server.security.ReuseDetectingAuthorizationService;

@Service
public class KillSwitchService {

    private final UserRepository users;
    private final JdbcTemplate jdbcTemplate;
    private final ReuseDetectingAuthorizationService authorizationService;

    public KillSwitchService(UserRepository users, JdbcTemplate jdbcTemplate,
                             ReuseDetectingAuthorizationService authorizationService) {
        this.users = users;
        this.jdbcTemplate = jdbcTemplate;
        this.authorizationService = authorizationService;
    }

    // Blocks new logins, then revokes every session (all devices) of this user.
    public int disable(Long userId) {
        User user = users.findById(userId).orElseThrow();
        if (user.getRoles().contains("ADMIN")) {
            throw new IllegalArgumentException("Admin accounts cannot be disabled.");
        }

        user.setEnabled(false);
        users.save(user);

        List<String> sids = jdbcTemplate.queryForList(
                "SELECT id FROM oauth2_authorization WHERE principal_name = ?",
                String.class, user.getEmail());
        sids.forEach(authorizationService::revokeSession);   // Redis revoked_sid + MySQL row + login session
        return sids.size();
    }

    public void enable(Long userId) {
        User user = users.findById(userId).orElseThrow();
        user.setEnabled(true);
        users.save(user);
    }
}