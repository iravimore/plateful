package com.plateful.order.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Component
public class RestaurantClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MenuItem(Long id, String name, int price, boolean veg, boolean available) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Restaurant(Long id, String name, String address, String area, String ownerEmail,
                             boolean openNow, boolean active, int deliveryFee, int minOrder, List<MenuItem> menu) {
    }

    private record RatingBody(int rating) {
    }

    private final RestClient http;

    public RestaurantClient(@Value("${services.restaurant}") String baseUrl) {
        this.http = Http.client(baseUrl);
    }

    public Restaurant find(Long id) {
        try {
            return http.get().uri("/internal/restaurants/{id}", id).retrieve().body(Restaurant.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found");
        } catch (RestClientException e) {
            throw Http.unavailable("restaurant", e);
        }
    }

    public void rate(Long id, int rating) {
        try {
            http.post().uri("/internal/restaurants/{id}/rating", id)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new RatingBody(rating))
                    .retrieve().toBodilessEntity();
        } catch (RestClientException e) {
            throw Http.unavailable("restaurant", e);
        }
    }
}
