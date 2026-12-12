package com.plateful.order.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class PaymentClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentResult(Long id, String status, String transactionRef) {
    }

    private record CreateRequest(Long orderId, Long userId, int amount, String paymentMethod, String cardLast4) {
    }

    private final RestClient http;

    public PaymentClient(@Value("${services.payment}") String baseUrl) {
        this.http = Http.client(baseUrl);
    }

    public PaymentResult create(Long orderId, Long userId, int amount, String method, String cardLast4) {
        try {
            return http.post().uri("/internal/payments")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new CreateRequest(orderId, userId, amount, method, cardLast4))
                    .retrieve().body(PaymentResult.class);
        } catch (RestClientException e) {
            throw Http.unavailable("payment", e);
        }
    }

    /** Returns the payment status after cancelling (REFUND_PENDING for paid orders, CANCELLED for cash). */
    public String cancel(Long orderId) {
        try {
            PaymentResult result = http.post().uri("/internal/payments/order/{id}/cancel", orderId)
                    .retrieve().body(PaymentResult.class);
            return result == null ? null : result.status();
        } catch (RestClientException e) {
            throw Http.unavailable("payment", e);
        }
    }

    public void collected(Long orderId) {
        try {
            http.post().uri("/internal/payments/order/{id}/collected", orderId).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw Http.unavailable("payment", e);
        }
    }

    public String statusOf(Long orderId) {
        try {
            PaymentResult result = http.get().uri("/internal/payments/order/{id}", orderId)
                    .retrieve().body(PaymentResult.class);
            return result == null ? null : result.status();
        } catch (RestClientException e) {
            throw Http.unavailable("payment", e);
        }
    }
}
