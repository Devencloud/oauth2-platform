package com.dev.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoders;

@Configuration
public class JwtDecoderConfig {

    // Verifies tokens using the auth server's public key (fetched from /oauth2/jwks via the issuer's discovery document)
    @Bean
    public ReactiveJwtDecoder jwtDecoder(@Value("${spring.security.oauth2.client.provider.auth.issuer-uri}") String issuer) {
        return ReactiveJwtDecoders.fromIssuerLocation(issuer);
    }
}