package com.plateful.order.web;

import com.plateful.order.model.FoodOrder;
import com.plateful.order.model.OrderStatus;
import com.plateful.order.service.OrderService;
import com.plateful.order.web.Dtos.Stats;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminOrderController {

    private final OrderService orders;

    public AdminOrderController(OrderService orders) {
        this.orders = orders;
    }

    @GetMapping("/orders")
    public List<FoodOrder> list(@RequestParam(required = false) OrderStatus status) {
        return orders.all(status);
    }

    @GetMapping("/stats")
    public Stats stats() {
        return orders.stats();
    }
}
