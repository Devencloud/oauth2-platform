package com.dev.auth_server.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.token.JwtEncodingContext;
import org.springframework.security.oauth2.server.authorization.token.OAuth2TokenCustomizer;

import com.dev.auth_server.user.User;
import com.dev.auth_server.user.UserRepository;

@Configuration
public class TokenClaimsConfig {

    // Runs just before Spring Authorization Server signs a JWT; lets us edit its claims
    @Bean
    public OAuth2TokenCustomizer<JwtEncodingContext> accessTokenClaims(UserRepository users) {
        return context -> {
            
            if (!OAuth2TokenType.ACCESS_TOKEN.equals(context.getTokenType())) {
                return;
            }

            
            String email = context.getPrincipal().getName();
            User user = users.findByEmail(email)
                    .orElseThrow(() -> new IllegalStateException("User not found: " + email));

            // Must be a plain ArrayList: the authorization is stored as JSON in MySQL,
            // and Spring's JSON reader only accepts allowlisted classes (not immutable lists).
            List<String> roles = Arrays.stream(user.getRoles().split(","))
                    .map(String::trim)
                    .collect(Collectors.toCollection(ArrayList::new));

            context.getClaims()
                    .subject(String.valueOf(user.getId()))   // sub = numeric user id instead of email
                    .claim("email", user.getEmail())
                    .claim("roles", roles)
                    // sid = id of the oauth2_authorization row = our session id.
                    // Same value on every refresh of this login.
                    .claim("sid", context.getAuthorization().getId());
        };
    }
}