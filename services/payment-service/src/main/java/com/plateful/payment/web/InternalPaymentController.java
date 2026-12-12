package com.plateful.payment.web;

import com.plateful.payment.model.Payment;
import com.plateful.payment.service.PaymentService;
import com.plateful.payment.web.Dtos.CreatePayment;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/payments")
public class InternalPaymentController {

    private final PaymentService payments;

    public InternalPaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Payment create(@Valid @RequestBody CreatePayment request) {
        return payments.create(request);
    }

    @GetMapping("/order/{orderId}")
    public Payment forOrder(@PathVariable Long orderId) {
        return payments.forOrder(orderId);
    }

    @PostMapping("/order/{orderId}/cancel")
    public Payment cancel(@PathVariable Long orderId) {
        return payments.cancel(orderId);
    }

    @PostMapping("/order/{orderId}/collected")
    public Payment collected(@PathVariable Long orderId) {
        return payments.collected(orderId);
    }
}
