package com.plateful.order.web;

import com.plateful.order.model.FoodOrder;
import com.plateful.order.model.OrderEvent;
import com.plateful.order.model.OrderStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Map;

public final class Dtos {

    private Dtos() {
    }

    public record Line(
            @NotNull(message = "Pick an item") Long menuItemId,
            @Min(value = 1, message = "Quantity must be at least 1")
            @Max(value = 20, message = "You can order up to 20 of one item") int quantity) {
    }

    public record PlaceOrderRequest(
            @NotNull(message = "Choose a restaurant") Long restaurantId,
            @NotEmpty(message = "Your cart is empty") List<@Valid Line> items,
            @NotBlank(message = "Delivery address is required") @Size(max = 300, message = "Address is too long") String address,
            @NotBlank(message = "Phone number is required") @Pattern(regexp = "\\d{10}", message = "Enter a 10-digit phone number") String phone,
            @NotBlank(message = "Choose a payment method") @Pattern(regexp = "COD|UPI|CARD", message = "Choose a payment method") String paymentMethod,
            @Size(max = 200, message = "Note is too long") String note,
            String cardLast4) {
    }

    public record StatusRequest(@NotNull(message = "Status is required") OrderStatus status) {
    }

    public record RatingRequest(
            @Min(value = 1, message = "Rating must be between 1 and 5")
            @Max(value = 5, message = "Rating must be between 1 and 5") int rating,
            @Size(max = 300, message = "Review is too long") String review) {
    }

    public record DeliveryEvent(@NotBlank(message = "Event is required") String event, String partnerName, String partnerPhone) {
    }

    public record OrderDetail(FoodOrder order, List<OrderEvent> events) {
    }

    public record DayStat(String date, long orders, long revenue) {
    }

    public record NamedCount(String name, long count) {
    }

    public record Stats(long totalOrders, long delivered, long cancelled, long active, long revenue, long todayOrders,
                        Map<String, Long> byStatus, List<NamedCount> topRestaurants, List<DayStat> last7Days) {
    }
}
