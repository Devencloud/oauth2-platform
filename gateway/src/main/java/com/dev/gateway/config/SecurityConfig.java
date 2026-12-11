package com.dev.gateway.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.client.oidc.web.server.logout.OidcClientInitiatedServerLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ReactiveClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizedClientRepository;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.authentication.RedirectServerAuthenticationEntryPoint;
import org.springframework.security.web.server.authentication.RedirectServerAuthenticationSuccessHandler;
import org.springframework.security.web.server.authentication.logout.DelegatingServerLogoutHandler;
import org.springframework.security.web.server.authentication.logout.SecurityContextServerLogoutHandler;
import org.springframework.security.web.server.authentication.logout.WebSessionServerLogoutHandler;
import org.springframework.security.web.server.csrf.CookieServerCsrfTokenRepository;
import org.springframework.security.web.server.csrf.CsrfToken;
import org.springframework.security.web.server.csrf.ServerCsrfTokenRequestAttributeHandler;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.WebFilter;

import com.dev.gateway.security.RevokedSessionWebFilter;

import reactor.core.publisher.Mono;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

        @Bean
        public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
                        ReactiveStringRedisTemplate redis,
                        ServerOAuth2AuthorizedClientRepository authorizedClients,
                        ReactiveClientRegistrationRepository clientRegistrations) {

                // After the gateway session is gone, send the browser to the auth server's
                // /connect/logout with id_token_hint, which comes back to Bites afterwards
                OidcClientInitiatedServerLogoutSuccessHandler oidcLogout =
                                new OidcClientInitiatedServerLogoutSuccessHandler(clientRegistrations);
                oidcLogout.setPostLogoutRedirectUri("http://localhost:5173/");

                return http
                                .csrf(csrf -> csrf
                                                // token goes in a cookie React can read (httpOnly=false)
                                                .csrfTokenRepository(
                                                                CookieServerCsrfTokenRepository.withHttpOnlyFalse())
                                                // accept the raw cookie value sent back in the X-XSRF-TOKEN header
                                                .csrfTokenRequestHandler(new ServerCsrfTokenRequestAttributeHandler()))
                                // uses the corsConfigurationSource bean below
                                .cors(Customizer.withDefaults())
                                .authorizeExchange(exchanges -> exchanges
                                                .pathMatchers("/oauth2/**", "/login/**").permitAll()
                                                .pathMatchers(HttpMethod.GET, "/api/restaurants/**").permitAll()
                                                .anyExchange().authenticated())
                                .exceptionHandling(exceptions -> exceptions
                                                .authenticationEntryPoint((exchange, exception) -> {

                                                        String path = exchange.getRequest()
                                                                        .getPath()
                                                                        .value();

                                                        // /api/** and /gw/** get a clean 401 instead of a redirect
                                                        if (path.startsWith("/api/") || path.startsWith("/gw/")) {
                                                                exchange.getResponse()
                                                                                .setStatusCode(HttpStatus.UNAUTHORIZED);

                                                                return exchange.getResponse().setComplete();
                                                        }

                                                        return new RedirectServerAuthenticationEntryPoint(
                                                                        "/oauth2/authorization/gateway")
                                                                        .commence(exchange, exception);
                                                }))
                                // after login, send the browser back to the React app
                                .oauth2Login(login -> login
                                                .authenticationSuccessHandler(
                                                                new RedirectServerAuthenticationSuccessHandler(
                                                                                "http://localhost:5173/")))
                                .oauth2Client(Customizer.withDefaults())
                                // NEW: POST /logout (CSRF required) -> clear security context + delete the
                                // Redis-backed WebSession -> redirect to the auth server's logout
                                .logout(logout -> logout
                                                .logoutHandler(new DelegatingServerLogoutHandler(
                                                                new SecurityContextServerLogoutHandler(),
                                                                new WebSessionServerLogoutHandler()))
                                                .logoutSuccessHandler(oidcLogout))
                                // reject sessions the auth server has revoked (checks Redis revoked_sid),
                                // runs before authorization, so nothing revoked reaches TokenRelay
                                .addFilterBefore(new RevokedSessionWebFilter(redis, authorizedClients),
                                                SecurityWebFiltersOrder.AUTHORIZATION)
                                .build();
        }

        // WebFlux creates the CSRF token lazily; this forces it on every request so the
        // cookie is always set
        @Bean
        public WebFilter csrfCookieWebFilter() {
                return (exchange, chain) -> {
                        Mono<CsrfToken> token = exchange.getAttributeOrDefault(CsrfToken.class.getName(), Mono.empty());
                        return token.then(chain.filter(exchange));
                };
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration config = new CorsConfiguration();
                config.setAllowedOrigins(List.of("http://localhost:5173"));
                config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
                config.setAllowedHeaders(List.of("Content-Type", "X-XSRF-TOKEN"));
                config.setAllowCredentials(true); // lets the browser send the session cookie

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", config);
                return source;
        }
}