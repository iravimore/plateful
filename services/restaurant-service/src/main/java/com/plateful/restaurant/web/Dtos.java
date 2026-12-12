package com.plateful.restaurant.web;

import com.plateful.restaurant.model.MenuItem;
import com.plateful.restaurant.model.Restaurant;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class Dtos {

    private Dtos() {
    }

    public record RestaurantDetail(Restaurant restaurant, List<MenuItem> menu) {
    }

    public record ItemHit(MenuItem item, Long restaurantId, String restaurantName, String cuisine) {
    }

    public record SearchResult(List<Restaurant> restaurants, List<ItemHit> items) {
    }

    public record MenuItemRequest(
            @NotBlank(message = "Item name is required") String name,
            String description,
            @NotBlank(message = "Category is required") String category,
            @Min(value = 1, message = "Price must be at least 1") int price,
            boolean veg,
            String imageUrl) {
    }

    public record RestaurantUpdate(
            @Min(value = 5, message = "Delivery time must be at least 5 minutes") Integer deliveryMinutes,
            @Min(value = 0, message = "Delivery fee can't be negative") Integer deliveryFee,
            @Min(value = 0, message = "Minimum order can't be negative") Integer minOrder,
            String description) {
    }

    public record NewRestaurant(
            @NotBlank(message = "Restaurant name is required") String name,
            @NotBlank(message = "Cuisine is required") String cuisine,
            @NotBlank(message = "Area is required") String area,
            @NotBlank(message = "Address is required") String address,
            String description,
            String imageUrl,
            @NotBlank(message = "Owner email is required") String ownerEmail,
            @Min(value = 5, message = "Delivery time must be at least 5 minutes") int deliveryMinutes,
            @Min(value = 0, message = "Delivery fee can't be negative") int deliveryFee,
            @Min(value = 0, message = "Minimum order can't be negative") int minOrder,
            boolean pureVeg) {
    }

    public record RatingRequest(
            @Min(value = 1, message = "Rating must be between 1 and 5") @Max(value = 5, message = "Rating must be between 1 and 5") int rating) {
    }

    public record AdminRow(Long id, String name, String cuisine, String area, String ownerEmail,
                           double rating, int ratingCount, boolean openNow, boolean active) {
    }

    /** What the order service needs to price and route an order; includes the owner, which the public view hides. */
    public record InternalRestaurant(Long id, String name, String address, String area, String ownerEmail,
                                     boolean openNow, boolean active, int deliveryFee, int minOrder,
                                     List<MenuItem> menu) {
    }
}
