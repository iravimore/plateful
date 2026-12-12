package com.plateful.restaurant.web;

import com.plateful.restaurant.service.CatalogService;
import com.plateful.restaurant.web.Dtos.InternalRestaurant;
import com.plateful.restaurant.web.Dtos.RatingRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Called by other services only; the gateway has no route for /internal. */
@RestController
@RequestMapping("/internal/restaurants")
public class InternalRestaurantController {

    private final CatalogService catalog;

    public InternalRestaurantController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}")
    public InternalRestaurant find(@PathVariable Long id) {
        return catalog.internalView(id);
    }

    @PostMapping("/{id}/rating")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rate(@PathVariable Long id, @Valid @RequestBody RatingRequest request) {
        catalog.addRating(id, request.rating());
    }
}
