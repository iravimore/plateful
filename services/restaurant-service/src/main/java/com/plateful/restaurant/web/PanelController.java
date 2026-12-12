package com.plateful.restaurant.web;

import com.plateful.restaurant.model.MenuItem;
import com.plateful.restaurant.model.Restaurant;
import com.plateful.restaurant.service.CatalogService;
import com.plateful.restaurant.web.Dtos.MenuItemRequest;
import com.plateful.restaurant.web.Dtos.RestaurantUpdate;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Everything a restaurant owner can do to their own restaurant and menu. */
@RestController
@RequestMapping("/api/restaurant-panel")
public class PanelController {

    private final CatalogService catalog;

    public PanelController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/restaurant")
    public Restaurant restaurant(@RequestHeader("X-User-Email") String email) {
        return catalog.mine(email);
    }

    @PutMapping("/restaurant")
    public Restaurant update(@RequestHeader("X-User-Email") String email, @Valid @RequestBody RestaurantUpdate update) {
        return catalog.update(email, update);
    }

    @PatchMapping("/restaurant/open")
    public Restaurant open(@RequestHeader("X-User-Email") String email, @RequestParam boolean value) {
        return catalog.setOpen(email, value);
    }

    @GetMapping("/menu")
    public List<MenuItem> menu(@RequestHeader("X-User-Email") String email) {
        return catalog.myMenu(email);
    }

    @PostMapping("/menu")
    @ResponseStatus(HttpStatus.CREATED)
    public MenuItem add(@RequestHeader("X-User-Email") String email, @Valid @RequestBody MenuItemRequest request) {
        return catalog.addItem(email, request);
    }

    @PutMapping("/menu/{id}")
    public MenuItem edit(@RequestHeader("X-User-Email") String email, @PathVariable Long id,
                         @Valid @RequestBody MenuItemRequest request) {
        return catalog.updateItem(email, id, request);
    }

    @PatchMapping("/menu/{id}/availability")
    public MenuItem availability(@RequestHeader("X-User-Email") String email, @PathVariable Long id,
                                 @RequestParam boolean value) {
        return catalog.setAvailable(email, id, value);
    }

    @DeleteMapping("/menu/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@RequestHeader("X-User-Email") String email, @PathVariable Long id) {
        catalog.deleteItem(email, id);
    }
}
