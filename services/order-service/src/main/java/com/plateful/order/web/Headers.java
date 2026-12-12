package com.plateful.order.web;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

final class Headers {

    private Headers() {
    }

    /** The gateway URL-encodes the display name so non-ASCII names survive as a header. */
    static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
