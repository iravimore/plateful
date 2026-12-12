package com.plateful.order.web;

import com.plateful.order.model.FoodOrder;
import com.plateful.order.service.OrderService;
import com.plateful.order.web.Dtos.StatusRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/restaurant-panel/orders")
public class RestaurantOrderController {

    private final OrderService orders;

    public RestaurantOrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping
    public List<FoodOrder> list(@RequestHeader("X-User-Email") String email) {
        return orders.forRestaurant(email);
    }

    @PatchMapping("/{id}/status")
    public FoodOrder updateStatus(@RequestHeader("X-User-Email") String email, @PathVariable Long id,
                                  @Valid @RequestBody StatusRequest request) {
        return orders.restaurantUpdate(email, id, request.status());
    }
}
