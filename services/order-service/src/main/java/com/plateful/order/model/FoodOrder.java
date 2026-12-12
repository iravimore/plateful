package com.plateful.order.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class FoodOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(length = 120)
    private String customerName;

    @Column(length = 15)
    private String customerPhone;

    @Column(nullable = false)
    private Long restaurantId;

    @Column(length = 120)
    private String restaurantName;

    @Column(length = 250)
    private String restaurantAddress;

    @JsonIgnore
    @Column(length = 160)
    private String restaurantOwnerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    private int subtotal;
    private int deliveryFee;
    private int tax;
    private int total;

    @Column(length = 10)
    private String paymentMethod;

    @Column(length = 20)
    private String paymentStatus;

    @Column(length = 300)
    private String deliveryAddress;

    @Column(length = 200)
    private String note;

    @Column(length = 120)
    private String partnerName;

    @Column(length = 15)
    private String partnerPhone;

    private Integer rating;

    @Column(length = 300)
    private String review;

    private Instant createdAt;
    private Instant updatedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    private List<OrderItem> items = new ArrayList<>();

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }
}
