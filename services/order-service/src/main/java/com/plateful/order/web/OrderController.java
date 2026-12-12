package com.plateful.order.web;

import com.plateful.order.model.FoodOrder;
import com.plateful.order.service.OrderService;
import com.plateful.order.web.Dtos.OrderDetail;
import com.plateful.order.web.Dtos.PlaceOrderRequest;
import com.plateful.order.web.Dtos.RatingRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;

    public OrderController(OrderService orders) {
        this.orders = orders;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FoodOrder place(@RequestHeader("X-User-Id") Long userId,
                           @RequestHeader("X-User-Name") String name,
                           @Valid @RequestBody PlaceOrderRequest request) {
        return orders.place(userId, Headers.decode(name), request);
    }

    @GetMapping
    public List<FoodOrder> mine(@RequestHeader("X-User-Id") Long userId) {
        return orders.mine(userId);
    }

    @GetMapping("/{id}")
    public OrderDetail detail(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return orders.detail(userId, id);
    }

    @PostMapping("/{id}/cancel")
    public FoodOrder cancel(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return orders.cancel(userId, id);
    }

    @PostMapping("/{id}/rating")
    public FoodOrder rate(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id,
                          @Valid @RequestBody RatingRequest request) {
        return orders.rate(userId, id, request);
    }
}
