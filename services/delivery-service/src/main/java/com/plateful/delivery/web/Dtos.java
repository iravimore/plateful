package com.plateful.delivery.web;

import com.plateful.delivery.model.DeliveryPartner;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public final class Dtos {

    private Dtos() {
    }

    public record CreateTask(
            @NotNull Long orderId, Long customerId, String customerName, String customerPhone,
            String restaurantName, String pickupAddress, String dropAddress, int orderTotal, int cashToCollect) {
    }

    public record LocationUpdate(
            @NotNull(message = "Latitude is required") @Min(value = -90, message = "Invalid latitude") @Max(value = 90, message = "Invalid latitude") Double lat,
            @NotNull(message = "Longitude is required") @Min(value = -180, message = "Invalid longitude") @Max(value = 180, message = "Invalid longitude") Double lng) {
    }

    public record Me(DeliveryPartner partner, long active, long completed) {
    }

    public record Track(String status, String partnerName, String partnerPhone, Double lat, Double lng, Instant updatedAt) {
    }
}
