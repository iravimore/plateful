package com.plateful.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Checks the bearer token, enforces the role for each area of the API and hands the
 * caller's identity to the downstream services as X-User-* headers. Any X-User-* header
 * sent by the client itself is dropped first so identity can't be spoofed.
 */
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    private static final String[] IDENTITY_HEADERS = {"X-User-Id", "X-User-Email", "X-User-Name", "X-User-Role"};

    private final SecretKey key;

    public AuthFilter(@Value("${app.jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();
        HttpMethod method = request.getMethod();

        ServerHttpRequest.Builder forwarded = request.mutate().headers(headers -> {
            for (String name : IDENTITY_HEADERS) {
                headers.remove(name);
            }
        });

        if (isPublic(path, method)) {
            return chain.filter(exchange.mutate().request(forwarded.build()).build());
        }

        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Please sign in to continue");
        }

        Claims claims;
        try {
            claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(authorization.substring(7))
                    .getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Your session has expired, please sign in again");
        }

        String role = claims.get("role", String.class);
        String required = requiredRole(path);
        if (required != null && !required.equals(role)) {
            return reject(exchange, HttpStatus.FORBIDDEN, "You don't have access to this section");
        }

        forwarded.header("X-User-Id", claims.getSubject());
        forwarded.header("X-User-Email", claims.get("email", String.class));
        forwarded.header("X-User-Name", URLEncoder.encode(String.valueOf(claims.get("name")), StandardCharsets.UTF_8));
        forwarded.header("X-User-Role", role);
        return chain.filter(exchange.mutate().request(forwarded.build()).build());
    }

    private boolean isPublic(String path, HttpMethod method) {
        if (!path.startsWith("/api/")) {
            return true;
        }
        if (path.startsWith("/api/auth/")) {
            return true;
        }
        return HttpMethod.GET.equals(method) && path.startsWith("/api/restaurants");
    }

    private String requiredRole(String path) {
        if (path.startsWith("/api/admin/")) return "ADMIN";
        if (path.startsWith("/api/restaurant-panel/")) return "RESTAURANT";
        if (path.startsWith("/api/delivery/track/")) return "CUSTOMER";
        if (path.startsWith("/api/delivery/")) return "DELIVERY";
        if (path.startsWith("/api/orders")) return "CUSTOMER";
        return null;
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
