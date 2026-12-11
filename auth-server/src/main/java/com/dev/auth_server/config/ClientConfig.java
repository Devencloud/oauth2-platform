package com.dev.auth_server.config;

import java.time.Duration;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.core.oidc.OidcScopes;
import org.springframework.security.oauth2.server.authorization.client.JdbcRegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;

@Configuration
public class ClientConfig {

    // Hashes with BCrypt and stores it as "{bcrypt}$2a$..."
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    // SAS reads clients from the oauth2_registered_client table
    @Bean
    public RegisteredClientRepository registeredClientRepository(JdbcTemplate jdbcTemplate) {
        return new JdbcRegisteredClientRepository(jdbcTemplate);
    }

    // Registers the gateway client once, if it isn't in the table yet
    // Creates the gateway client, or updates it to match this code on every startup
    @Bean
    public ApplicationRunner seedGatewayClient(RegisteredClientRepository clients,
            PasswordEncoder encoder,
            @Value("${GATEWAY_CLIENT_SECRET}") String gatewaySecret) {
        return args -> {
            RegisteredClient existing = clients.findByClientId("gateway");
            String id = (existing != null) ? existing.getId() : UUID.randomUUID().toString();

            RegisteredClient gateway = RegisteredClient.withId(id)
                    .clientId("gateway")
                    .clientName("Gateway")
                    .clientSecret(encoder.encode(gatewaySecret))
                    .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                    .redirectUri("http://localhost:8081/login/oauth2/code/gateway")
                    .postLogoutRedirectUri("http://localhost:5173/")
                    .scope(OidcScopes.OPENID)
                    .scope(OidcScopes.PROFILE)
                    .scope(OidcScopes.EMAIL)
                    .clientSettings(ClientSettings.builder()
                            .requireProofKey(true)
                            .requireAuthorizationConsent(false)
                            .build())
                    .tokenSettings(TokenSettings.builder()
                            .accessTokenTimeToLive(Duration.ofMinutes(15))
                            .refreshTokenTimeToLive(Duration.ofDays(2))
                            .reuseRefreshTokens(false)
                            .build())
                    .build();

            clients.save(gateway); // insert if new id, update if existing id
        };
    }
}