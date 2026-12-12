package com.plateful.delivery.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "delivery_tasks")
@Getter
@Setter
@NoArgsConstructor
public class DeliveryTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Guards against two riders accepting the same request at the same moment. */
    @Version
    private Long version;

    @Column(nullable = false, unique = true)
    private Long orderId;

    private Long customerId;

    @Column(length = 120)
    private String customerName;

    @Column(length = 15)
    private String customerPhone;

    @Column(length = 120)
    private String restaurantName;

    @Column(length = 250)
    private String pickupAddress;

    @Column(length = 300)
    private String dropAddress;

    private int orderTotal;
    private int cashToCollect;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    @Column(length = 160)
    private String partnerEmail;

    @Column(length = 120)
    private String partnerName;

    @Column(length = 15)
    private String partnerPhone;

    private Double lat;
    private Double lng;
    private Instant locationUpdatedAt;

    private Instant createdAt;
    private Instant acceptedAt;
    private Instant deliveredAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }
}
