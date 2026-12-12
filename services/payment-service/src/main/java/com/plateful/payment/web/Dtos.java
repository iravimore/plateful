package com.plateful.payment.web;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public final class Dtos {

    private Dtos() {
    }

    public record CreatePayment(
            @NotNull(message = "Order is required") Long orderId,
            @NotNull(message = "User is required") Long userId,
            @Min(value = 1, message = "Amount must be positive") int amount,
            @NotBlank(message = "Payment method is required") String paymentMethod,
            String cardLast4) {
    }
}
