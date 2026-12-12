package com.plateful.order.service;

public final class Pricing {

    private static final int TAX_PERCENT = 5;

    private Pricing() {
    }

    /** GST on the food total, rounded to the nearest rupee (halves round up). */
    public static int taxFor(int subtotal) {
        return (subtotal * TAX_PERCENT + 50) / 100;
    }
}
