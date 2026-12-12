package com.plateful.restaurant.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "restaurants")
@Getter
@Setter
@NoArgsConstructor
public class Restaurant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 60)
    private String cuisine;

    @Column(length = 80)
    private String area;

    @Column(length = 250)
    private String address;

    @Column(length = 500)
    private String description;

    @Column(length = 600)
    private String imageUrl;

    private double rating;
    private int ratingCount;
    private int deliveryMinutes;
    private int deliveryFee;
    private int minOrder;
    private boolean pureVeg;
    private boolean openNow = true;
    private boolean active = true;

    @JsonIgnore
    @Column(nullable = false, length = 160)
    private String ownerEmail;
}
