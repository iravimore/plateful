package com.plateful.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Maps public API paths to the service that owns them. Anything under /internal
 * is deliberately not routed, so service-to-service calls stay inside the cluster.
 */
@Configuration
public class RouteConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder,
                               @Value("${services.user}") String user,
                               @Value("${services.restaurant}") String restaurant,
                               @Value("${services.order}") String order,
                               @Value("${services.payment}") String payment,
                               @Value("${services.delivery}") String delivery) {
        return builder.routes()
                // order matters: the restaurant panel's order endpoints must win over /api/restaurant-panel/**
                .route("restaurant-panel-orders", r -> r.path("/api/restaurant-panel/orders/**").uri(order))
                .route("orders", r -> r.path("/api/orders/**", "/api/admin/orders/**", "/api/admin/stats/**").uri(order))
                .route("users", r -> r.path("/api/auth/**", "/api/users/**", "/api/admin/users/**").uri(user))
                .route("restaurants", r -> r.path("/api/restaurants/**", "/api/restaurant-panel/**", "/api/admin/restaurants/**").uri(restaurant))
                .route("payments", r -> r.path("/api/admin/payments/**").uri(payment))
                .route("delivery", r -> r.path("/api/delivery/**", "/api/admin/delivery/**").uri(delivery))
                .build();
    }
}
