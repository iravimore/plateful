package com.plateful.payment.service;

import com.plateful.payment.model.Payment;
import com.plateful.payment.model.PaymentStatus;
import com.plateful.payment.repo.PaymentRepository;
import com.plateful.payment.web.Dtos.CreatePayment;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.util.List;

@Service
public class PaymentService {

    private final PaymentRepository payments;
    private final SecureRandom random = new SecureRandom();

    public PaymentService(PaymentRepository payments) {
        this.payments = payments;
    }

    @Transactional
    public Payment create(CreatePayment request) {
        return payments.findByOrderId(request.orderId()).orElseGet(() -> {
            Payment payment = new Payment();
            payment.setOrderId(request.orderId());
            payment.setUserId(request.userId());
            payment.setAmount(request.amount());
            payment.setPaymentMethod(request.paymentMethod());
            if ("COD".equals(request.paymentMethod())) {
                payment.setStatus(PaymentStatus.PENDING);
            } else {
                payment.setStatus(PaymentStatus.PAID);
                payment.setTransactionRef(reference("TXN"));
                payment.setCardLast4(request.cardLast4());
            }
            return payments.save(payment);
        });
    }

    @Transactional(readOnly = true)
    public Payment forOrder(Long orderId) {
        return payments.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    /** Paid orders go to the refund queue; cash orders simply have nothing to collect any more. */
    @Transactional
    public Payment cancel(Long orderId) {
        Payment payment = forOrder(orderId);
        if (payment.getStatus() == PaymentStatus.PAID) {
            payment.setStatus(PaymentStatus.REFUND_PENDING);
        } else if (payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.CANCELLED);
        }
        return payment;
    }

    @Transactional
    public Payment collected(Long orderId) {
        Payment payment = forOrder(orderId);
        if (payment.getStatus() == PaymentStatus.PENDING) {
            payment.setStatus(PaymentStatus.COLLECTED);
        }
        return payment;
    }

    @Transactional(readOnly = true)
    public List<Payment> all(PaymentStatus status) {
        PageRequest page = PageRequest.of(0, 300, Sort.by(Sort.Direction.DESC, "id"));
        return status == null ? payments.findAll(page).getContent() : payments.findByStatusOrderByIdDesc(status, page);
    }

    @Transactional
    public Payment refund(Long id) {
        Payment payment = payments.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (payment.getStatus() != PaymentStatus.REFUND_PENDING && payment.getStatus() != PaymentStatus.PAID) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only paid payments or pending refunds can be refunded");
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        payment.setRefundRef(reference("RFD"));
        return payment;
    }

    private String reference(String prefix) {
        return prefix + (100000000 + random.nextInt(900000000));
    }
}
