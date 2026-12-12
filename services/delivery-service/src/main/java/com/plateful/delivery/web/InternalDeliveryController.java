package com.plateful.delivery.web;

import com.plateful.delivery.model.DeliveryTask;
import com.plateful.delivery.service.DeliveryService;
import com.plateful.delivery.web.Dtos.CreateTask;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/delivery")
public class InternalDeliveryController {

    private final DeliveryService delivery;

    public InternalDeliveryController(DeliveryService delivery) {
        this.delivery = delivery;
    }

    @PostMapping("/tasks")
    @ResponseStatus(HttpStatus.CREATED)
    public DeliveryTask create(@Valid @RequestBody CreateTask request) {
        return delivery.createTask(request);
    }

    @PostMapping("/tasks/order/{orderId}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long orderId) {
        delivery.cancelByOrder(orderId);
    }
}
