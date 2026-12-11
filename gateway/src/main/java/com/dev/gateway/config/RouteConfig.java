
package com.dev.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RouteConfig {

    @Bean
    public RouteLocator resourceServiceRoute(RouteLocatorBuilder builder) {

        return builder.routes()
                .route("resource-service", route -> route
                        .path("/api/**")
                        .filters(filters -> filters.tokenRelay())
                        .uri("http://localhost:8080"))
                .build();
    }
}
