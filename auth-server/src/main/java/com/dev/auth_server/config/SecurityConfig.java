package com.dev.auth_server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;

import com.dev.auth_server.security.LoginRateLimitFilter;
import com.dev.auth_server.security.LoginRateLimiter;
import com.dev.auth_server.security.RevokingLogoutSuccessHandler;

@Configuration
public class SecurityConfig {

    // Chain 1: OAuth2/OIDC endpoints (/oauth2/authorize, /oauth2/token, /oauth2/jwks, discovery, logout...)
    @Bean
    @Order(1)
    public SecurityFilterChain authorizationServerChain(HttpSecurity http,
            RevokingLogoutSuccessHandler revokingLogoutSuccessHandler) throws Exception {
        http
            .oauth2AuthorizationServer(authServer -> {
                http.securityMatcher(authServer.getEndpointsMatcher());   // this chain handles only OAuth2 URLs
                authServer.oidc(oidc -> oidc
                        // /connect/logout: revoke the session (sid), then Spring clears the login cookie and redirects
                        .logoutEndpoint(logout -> logout.logoutResponseHandler(revokingLogoutSuccessHandler)));
            })
            .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
            // a browser hitting /oauth2/authorize without being logged in -> send to our login page
            .exceptionHandling(ex -> ex.defaultAuthenticationEntryPointFor(
                    new LoginUrlAuthenticationEntryPoint("/login"),
                    new MediaTypeRequestMatcher(MediaType.TEXT_HTML)));

        return http.build();
    }

    // Chain 2: everything else: login, register, admin pages
        @Bean
    @Order(2)
    public SecurityFilterChain loginChain(HttpSecurity http, LoginRateLimiter loginRateLimiter,
            com.dev.auth_server.security.RoleBasedLoginSuccessHandler successHandler) throws Exception {
        http
            // brute-force protection: blocked emails are stopped before the password check
            .addFilterBefore(new LoginRateLimitFilter(loginRateLimiter), UsernamePasswordAuthenticationFilter.class)
            .authorizeHttpRequests(auth -> auth
                    // /demo/** = refresh-token theft demo; DemoLeakController allows localhost only
                    .requestMatchers("/login", "/register", "/error", "/demo/**").permitAll()
                    .requestMatchers("/admin/**").hasRole("ADMIN")
                    .anyRequest().authenticated())
            .formLogin(form -> form
                    .loginPage("/login")          // our page instead of Spring's default
                    .usernameParameter("email")
                    .successHandler(successHandler)
                    .permitAll());

        return http.build();
    }
}