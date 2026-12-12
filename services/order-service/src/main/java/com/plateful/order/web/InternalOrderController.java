package com.plateful.order.web;

import com.plateful.order.model.FoodOrder;
import com.plateful.order.service.OrderService;
import com.plateful.order.web.Dtos.DeliveryEvent;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Called by the delivery service as a rider picks up and hands over an order. */
@RestController
@RequestMapping("/internal/orders")
public class InternalOrderController {

    private final OrderService orders;

    public InternalOrderController(OrderService orders) {
        this.orders = orders;
    }

    @PatchMapping("/{id}/delivery")
    public FoodOrder delivery(@PathVariable Long id, @Valid @RequestBody DeliveryEvent event) {
        return orders.deliveryEvent(id, event);
    }
}
