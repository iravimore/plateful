package com.plateful.payment.web;

import com.plateful.payment.model.Payment;
import com.plateful.payment.model.PaymentStatus;
import com.plateful.payment.service.PaymentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/payments")
public class AdminPaymentController {

    private final PaymentService payments;

    public AdminPaymentController(PaymentService payments) {
        this.payments = payments;
    }

    @GetMapping
    public List<Payment> list(@RequestParam(required = false) PaymentStatus status) {
        return payments.all(status);
    }

    @PostMapping("/{id}/refund")
    public Payment refund(@PathVariable Long id) {
        return payments.refund(id);
    }
}
