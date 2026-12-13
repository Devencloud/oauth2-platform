package com.dev.auth_server.security;

import java.io.IOException;
import java.net.URI;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Component;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RoleBasedLoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private static final String FRONTEND = "http://localhost:5173/";

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        SavedRequest saved = new HttpSessionRequestCache().getRequest(request, response);

        // A normal user can't open admin pages, so ignore that saved page.
        if (!isAdmin(authentication) && saved != null
                && URI.create(saved.getRedirectUrl()).getPath().startsWith("/admin")) {
            new HttpSessionRequestCache().removeRequest(request, response);
            getRedirectStrategy().sendRedirect(request, response, FRONTEND);
            return;
        }
        // Everything else (including /oauth2/authorize from Bites) keeps the normal behaviour.
        super.onAuthenticationSuccess(request, response, authentication);
    }

    // Used only when there is no saved page.
    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) {
        return isAdmin(authentication) ? "/admin/users" : FRONTEND;
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}