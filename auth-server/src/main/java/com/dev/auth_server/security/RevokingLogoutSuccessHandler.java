package com.dev.auth_server.security;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.endpoint.OidcParameterNames;
import org.springframework.security.oauth2.server.authorization.OAuth2Authorization;
import org.springframework.security.oauth2.server.authorization.OAuth2TokenType;
import org.springframework.security.oauth2.server.authorization.oidc.authentication.OidcLogoutAuthenticationToken;
import org.springframework.security.oauth2.server.authorization.oidc.web.authentication.OidcLogoutAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

@Component
public class RevokingLogoutSuccessHandler implements AuthenticationSuccessHandler {

    private static final OAuth2TokenType ID_TOKEN_TYPE = new OAuth2TokenType(OidcParameterNames.ID_TOKEN);

    private final ReuseDetectingAuthorizationService authorizationService;
    private final AuthenticationSuccessHandler springDefault = new OidcLogoutAuthenticationSuccessHandler();

    public RevokingLogoutSuccessHandler(ReuseDetectingAuthorizationService authorizationService) {
        this.authorizationService = authorizationService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        OidcLogoutAuthenticationToken logout = (OidcLogoutAuthenticationToken) authentication;

        OAuth2Authorization authorization =
                authorizationService.findByToken(logout.getIdTokenHint(), ID_TOKEN_TYPE);
        if (authorization != null) {
            authorizationService.revokeSession(authorization.getId());   // id = sid
        }

        springDefault.onAuthenticationSuccess(request, response, authentication);
    }
}