package com.plateful.delivery.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Tells the order service when a rider is assigned, picks an order up or hands it over. */
@Component
public class OrderClient {

    private static final Pattern MESSAGE = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");

    private record EventRequest(String event, String partnerName, String partnerPhone) {
    }

    private final RestClient http;

    public OrderClient(@Value("${services.order}") String baseUrl) {
        HttpClient jdk = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.http = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    public void send(Long orderId, String event, String partnerName, String partnerPhone) {
        try {
            http.patch().uri("/internal/orders/{id}/delivery", orderId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new EventRequest(event, partnerName, partnerPhone))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            Matcher matcher = MESSAGE.matcher(e.getResponseBodyAsString());
            String message = matcher.find() ? matcher.group(1) : "The order couldn't be updated";
            throw new ResponseStatusException(e.getStatusCode(), message);
        } catch (RestClientException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "The order service isn't responding right now. Please try again in a moment.", e);
        }
    }
}
