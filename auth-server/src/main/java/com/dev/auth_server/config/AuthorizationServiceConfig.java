package com.dev.auth_server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.server.authorization.JdbcOAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.OAuth2AuthorizationService;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;

import com.dev.auth_server.security.LoginSessionRegistry;
import com.dev.auth_server.security.ReuseDetectingAuthorizationService;

@Configuration
public class AuthorizationServiceConfig {

    // MySQL stores the authorizations; the wrapper adds refresh token reuse detection (Redis)
    // and ends the login session on revocation (LoginSessionRegistry).
    // Declared as the wrapper type so the logout handler can inject it and call revokeSession().
    @Bean
    public ReuseDetectingAuthorizationService authorizationService(JdbcTemplate jdbcTemplate,
            RegisteredClientRepository registeredClientRepository,
            StringRedisTemplate redis,
            LoginSessionRegistry loginSessionRegistry) {
        OAuth2AuthorizationService jdbcService =
                new JdbcOAuth2AuthorizationService(jdbcTemplate, registeredClientRepository);
        return new ReuseDetectingAuthorizationService(jdbcService, redis, loginSessionRegistry);
    }
}