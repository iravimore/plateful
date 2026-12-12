package com.plateful.order.client;

import org.springframework.http.HttpStatus;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

import java.net.http.HttpClient;
import java.time.Duration;

final class Http {

    private Http() {
    }

    static RestClient client(String baseUrl) {
        HttpClient jdk = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(8));
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    static ResponseStatusException unavailable(String what, Exception cause) {
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                "The " + what + " service isn't responding right now. Please try again in a moment.", cause);
    }
}
