package com.plateful.restaurant.web;

import com.plateful.restaurant.model.Restaurant;
import com.plateful.restaurant.service.CatalogService;
import com.plateful.restaurant.web.Dtos.RestaurantDetail;
import com.plateful.restaurant.web.Dtos.SearchResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

    private final CatalogService catalog;

    public RestaurantController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    public List<Restaurant> list(@RequestParam(required = false) String cuisine,
                                 @RequestParam(defaultValue = "false") boolean veg,
                                 @RequestParam(required = false) String sort) {
        return catalog.list(cuisine, veg, sort);
    }

    @GetMapping("/cuisines")
    public List<String> cuisines() {
        return catalog.cuisines();
    }

    @GetMapping("/search")
    public SearchResult search(@RequestParam String q) {
        return catalog.search(q);
    }

    @GetMapping("/{id}")
    public RestaurantDetail detail(@PathVariable Long id) {
        return catalog.detail(id);
    }
}
