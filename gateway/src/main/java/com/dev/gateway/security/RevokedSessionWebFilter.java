package com.dev.gateway.security;

import java.text.ParseException;

import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.client.web.server.ServerOAuth2AuthorizedClientRepository;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.server.WebSession;

import com.nimbusds.jwt.JWTParser;

import reactor.core.publisher.Mono;

// Rejects requests whose session (sid inside the access token) was revoked by the auth server.
// Not a @Component on purpose: it is added to the security chain in SecurityConfig, once.
public class RevokedSessionWebFilter implements WebFilter {

    private static final String REVOKED_SID_PREFIX = "auth:revoked_sid:";

    private final ReactiveStringRedisTemplate redis;
    private final ServerOAuth2AuthorizedClientRepository clients;

    public RevokedSessionWebFilter(ReactiveStringRedisTemplate redis,
            ServerOAuth2AuthorizedClientRepository clients) {
        this.redis = redis;
        this.clients = clients;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        return isRevoked(exchange)
                .flatMap(revoked -> revoked ? reject(exchange) : chain.filter(exchange));
    }

    // true only when this request has a logged-in session whose sid is marked revoked in Redis
    private Mono<Boolean> isRevoked(ServerWebExchange exchange) {
        return ReactiveSecurityContextHolder.getContext()
                .flatMap(context -> Mono.justOrEmpty(context.getAuthentication()))
                .ofType(OAuth2AuthenticationToken.class)
                .flatMap(auth -> loadClient(auth, exchange))
                .flatMap(client -> sidOf(client.getAccessToken().getTokenValue()))
                .flatMap(sid -> redis.hasKey(REVOKED_SID_PREFIX + sid))
                .defaultIfEmpty(false);
    }

    // separate method with an explicit return type, so Java knows what the generic call returns
    private Mono<OAuth2AuthorizedClient> loadClient(OAuth2AuthenticationToken auth, ServerWebExchange exchange) {
        return clients.loadAuthorizedClient("gateway", auth, exchange);
    }

    // reads the sid claim from the token text (no signature check, expiry is ignored)
    private static Mono<String> sidOf(String accessToken) {
        try {
            return Mono.justOrEmpty(JWTParser.parse(accessToken).getJWTClaimsSet().getStringClaim("sid"));
        } catch (ParseException e) {
            return Mono.empty();
        }
    }

    // destroy the gateway session, then answer 401
    private Mono<Void> reject(ServerWebExchange exchange) {
        return exchange.getSession()
                .flatMap(WebSession::invalidate)
                .then(Mono.defer(() -> {
                    exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
                    return exchange.getResponse().setComplete();
                }));
    }
}