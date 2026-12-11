package com.dev.auth_server.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.dev.auth_server.security.ReuseDetectingAuthorizationService;


@RestController
public class DemoLeakController {

    private static final Set<String> LOCALHOST = Set.of("127.0.0.1", "0:0:0:0:0:0:0:1", "::1");

    private final JdbcTemplate jdbcTemplate;
    private final ReuseDetectingAuthorizationService authorizationService;

    public DemoLeakController(JdbcTemplate jdbcTemplate,
                              ReuseDetectingAuthorizationService authorizationService) {
        this.jdbcTemplate = jdbcTemplate;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/demo/stolen-refresh-token")
    public Map<String, String> stolenRefreshToken(HttpServletRequest request) {
        if (!LOCALHOST.contains(request.getRemoteAddr())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        // newest session that holds a refresh token = the user who logged in last
        List<String> ids = jdbcTemplate.queryForList(
                "SELECT id FROM oauth2_authorization WHERE refresh_token_value IS NOT NULL "
                        + "ORDER BY refresh_token_issued_at DESC LIMIT 1",
                String.class);
        if (ids.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No logged-in session");
        }

        OAuth2Authorization authorization = authorizationService.findById(ids.get(0));
        if (authorization == null || authorization.getRefreshToken() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No logged-in session");
        }

        Map<String, String> leak = new LinkedHashMap<>();
        leak.put("email", authorization.getPrincipalName());
        leak.put("sid", authorization.getId());
        leak.put("refreshToken", authorization.getRefreshToken().getToken().getTokenValue());
        return leak;
    }
}