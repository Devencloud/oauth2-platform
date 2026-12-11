package com.dev.gateway.controller;

import java.time.Instant;
import java.util.Map;

import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import reactor.core.publisher.Mono;

@RestController
public class MeController {

    private final ReactiveJwtDecoder jwtDecoder;

    public MeController(ReactiveJwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    
    @GetMapping("/gw/me")
    public Mono<Map<String, Object>> me(@RegisteredOAuth2AuthorizedClient("gateway") OAuth2AuthorizedClient client) {
        String accessToken = client.getAccessToken().getTokenValue();

        return jwtDecoder.decode(accessToken)
                .map(jwt -> Map.of(
                        "claims", jwt.getClaims(),
                        "accessTokenExpiresAt", jwt.getExpiresAt(),
                        "serverTime", Instant.now()));
    }
}