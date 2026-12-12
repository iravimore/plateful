package com.plateful.restaurant.web;

import com.plateful.restaurant.model.Restaurant;
import com.plateful.restaurant.service.CatalogService;
import com.plateful.restaurant.web.Dtos.AdminRow;
import com.plateful.restaurant.web.Dtos.NewRestaurant;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/restaurants")
public class AdminRestaurantController {

    private final CatalogService catalog;

    public AdminRestaurantController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<AdminRow> list() {
        return catalog.adminList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Restaurant create(@Valid @RequestBody NewRestaurant request) {
        return catalog.create(request);
    }

    @PatchMapping("/{id}/active")
    public Restaurant active(@PathVariable Long id, @RequestParam boolean value) {
        return catalog.setActive(id, value);
    }
}
