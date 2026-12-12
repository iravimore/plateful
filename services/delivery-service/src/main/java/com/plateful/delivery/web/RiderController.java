package com.plateful.delivery.web;

import com.plateful.delivery.model.DeliveryTask;
import com.plateful.delivery.service.DeliveryService;
import com.plateful.delivery.web.Dtos.LocationUpdate;
import com.plateful.delivery.web.Dtos.Me;
import com.plateful.delivery.web.Dtos.Track;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/delivery")
public class RiderController {

    private final DeliveryService delivery;

    public RiderController(DeliveryService delivery) {
        this.delivery = delivery;
    }

    @GetMapping("/me")
    public Me me(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Name") String name) {
        return delivery.me(email, Headers.decode(name));
    }

    @GetMapping("/requests")
    public List<DeliveryTask> requests() {
        return delivery.openRequests();
    }

    @GetMapping("/my")
    public List<DeliveryTask> mine(@RequestHeader("X-User-Email") String email) {
        return delivery.mine(email);
    }

    @PostMapping("/tasks/{id}/accept")
    public DeliveryTask accept(@RequestHeader("X-User-Email") String email, @RequestHeader("X-User-Name") String name,
                               @PathVariable Long id) {
        return delivery.accept(id, email, Headers.decode(name));
    }

    @PostMapping("/tasks/{id}/pickup")
    public DeliveryTask pickUp(@RequestHeader("X-User-Email") String email, @PathVariable Long id) {
        return delivery.pickUp(id, email);
    }

    @PostMapping("/tasks/{id}/deliver")
    public DeliveryTask deliver(@RequestHeader("X-User-Email") String email, @PathVariable Long id) {
        return delivery.deliver(id, email);
    }

    @PostMapping("/tasks/{id}/location")
    public DeliveryTask location(@RequestHeader("X-User-Email") String email, @PathVariable Long id,
                                 @Valid @RequestBody LocationUpdate location) {
        return delivery.updateLocation(id, email, location);
    }

    /** Used by the customer's order page to show who is delivering and where they were last seen. */
    @GetMapping("/track/{orderId}")
    public Track track(@RequestHeader("X-User-Id") Long userId, @PathVariable Long orderId) {
        return delivery.track(orderId, userId);
    }
}
