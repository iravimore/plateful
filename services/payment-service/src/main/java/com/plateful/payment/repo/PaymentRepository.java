package com.plateful.payment.repo;

import com.plateful.payment.model.Payment;
import com.plateful.payment.model.PaymentStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByOrderId(Long orderId);

    List<Payment> findByStatusOrderByIdDesc(PaymentStatus status, Pageable pageable);
}
