package com.plateful.delivery.web;

import com.plateful.delivery.model.DeliveryPartner;
import com.plateful.delivery.model.DeliveryTask;
import com.plateful.delivery.service.DeliveryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/delivery")
public class AdminDeliveryController {

    private final DeliveryService delivery;

    public AdminDeliveryController(DeliveryService delivery) {
        this.delivery = delivery;
    }

    @GetMapping("/partners")
    public List<DeliveryPartner> partners() {
        return delivery.allPartners();
    }

    @PatchMapping("/partners/{id}/blocked")
    public DeliveryPartner blocked(@PathVariable Long id, @RequestParam boolean value) {
        return delivery.setBlocked(id, value);
    }

    @GetMapping("/tasks")
    public List<DeliveryTask> tasks() {
        return delivery.recentTasks();
    }
}
