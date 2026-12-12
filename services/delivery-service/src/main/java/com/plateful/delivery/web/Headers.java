package com.plateful.delivery.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

final class Headers {

    private Headers() {
    }

    static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
