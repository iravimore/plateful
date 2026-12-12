package com.plateful.order.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class DeliveryClient {

    public record TaskRequest(Long orderId, Long customerId, String customerName, String customerPhone,
                              String restaurantName, String pickupAddress, String dropAddress,
                              int orderTotal, int cashToCollect) {
    }

    private final RestClient http;

    public DeliveryClient(@Value("${services.delivery}") String baseUrl) {
        this.http = Http.client(baseUrl);
    }

    public void createTask(TaskRequest request) {
        try {
            http.post().uri("/internal/delivery/tasks")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw Http.unavailable("delivery", e);
        }
    }

    public void cancelTask(Long orderId) {
        try {
            http.post().uri("/internal/delivery/tasks/order/{id}/cancel", orderId).retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw Http.unavailable("delivery", e);
        }
    }
}
