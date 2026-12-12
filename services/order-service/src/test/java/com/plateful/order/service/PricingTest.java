package com.plateful.order.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PricingTest {

    @Test
    void taxIsFivePercentRoundedToTheNearestRupee() {
        assertEquals(5, Pricing.taxFor(100));
        assertEquals(10, Pricing.taxFor(199));
        assertEquals(13, Pricing.taxFor(250));
        assertEquals(0, Pricing.taxFor(0));
    }
}
