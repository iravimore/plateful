package com.plateful.restaurant.service;

import com.plateful.restaurant.model.MenuItem;
import com.plateful.restaurant.model.Restaurant;
import com.plateful.restaurant.repo.MenuItemRepository;
import com.plateful.restaurant.repo.RestaurantRepository;
import com.plateful.restaurant.web.Dtos.AdminRow;
import com.plateful.restaurant.web.Dtos.InternalRestaurant;
import com.plateful.restaurant.web.Dtos.ItemHit;
import com.plateful.restaurant.web.Dtos.MenuItemRequest;
import com.plateful.restaurant.web.Dtos.NewRestaurant;
import com.plateful.restaurant.web.Dtos.RestaurantDetail;
import com.plateful.restaurant.web.Dtos.RestaurantUpdate;
import com.plateful.restaurant.web.Dtos.SearchResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CatalogService {

    private final RestaurantRepository restaurants;
    private final MenuItemRepository menu;

    public CatalogService(RestaurantRepository restaurants, MenuItemRepository menu) {
        this.restaurants = restaurants;
        this.menu = menu;
    }

    // ---- browsing -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Restaurant> list(String cuisine, boolean vegOnly, String sort) {
        Comparator<Restaurant> order = switch (sort == null ? "rating" : sort) {
            case "time" -> Comparator.comparingInt(Restaurant::getDeliveryMinutes);
            case "fee" -> Comparator.comparingInt(Restaurant::getDeliveryFee);
            default -> Comparator.comparingDouble(Restaurant::getRating).reversed();
        };
        return restaurants.findByActiveTrue().stream()
                .filter(r -> cuisine == null || cuisine.isBlank() || r.getCuisine().equalsIgnoreCase(cuisine))
                .filter(r -> !vegOnly || r.isPureVeg())
                .sorted(order.thenComparing(Restaurant::getName))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> cuisines() {
        return restaurants.activeCuisines();
    }

    @Transactional(readOnly = true)
    public RestaurantDetail detail(Long id) {
        Restaurant restaurant = get(id);
        if (!restaurant.isActive()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found");
        }
        return new RestaurantDetail(restaurant, menu.findByRestaurantIdOrderByIdAsc(id));
    }

    @Transactional(readOnly = true)
    public SearchResult search(String query) {
        String pattern = "%" + query.trim().toLowerCase() + "%";
        List<Restaurant> matchingRestaurants = restaurants.search(pattern);
        List<MenuItem> matchingItems = menu.search(pattern, PageRequest.of(0, 40));
        Map<Long, Restaurant> owners = restaurants.findAllById(
                matchingItems.stream().map(MenuItem::getRestaurantId).distinct().toList())
                .stream().collect(Collectors.toMap(Restaurant::getId, Function.identity()));
        List<ItemHit> hits = matchingItems.stream()
                .map(item -> {
                    Restaurant owner = owners.get(item.getRestaurantId());
                    return new ItemHit(item, owner.getId(), owner.getName(), owner.getCuisine());
                })
                .toList();
        return new SearchResult(matchingRestaurants, hits);
    }

    // ---- restaurant panel -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public Restaurant mine(String ownerEmail) {
        return restaurants.findByOwnerEmailIgnoreCase(ownerEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No restaurant is linked to this account"));
    }

    @Transactional
    public Restaurant setOpen(String ownerEmail, boolean open) {
        Restaurant restaurant = mine(ownerEmail);
        restaurant.setOpenNow(open);
        return restaurant;
    }

    @Transactional
    public Restaurant update(String ownerEmail, RestaurantUpdate update) {
        Restaurant restaurant = mine(ownerEmail);
        if (update.deliveryMinutes() != null) restaurant.setDeliveryMinutes(update.deliveryMinutes());
        if (update.deliveryFee() != null) restaurant.setDeliveryFee(update.deliveryFee());
        if (update.minOrder() != null) restaurant.setMinOrder(update.minOrder());
        if (update.description() != null) restaurant.setDescription(update.description().trim());
        return restaurant;
    }

    @Transactional(readOnly = true)
    public List<MenuItem> myMenu(String ownerEmail) {
        return menu.findByRestaurantIdOrderByIdAsc(mine(ownerEmail).getId());
    }

    @Transactional
    public MenuItem addItem(String ownerEmail, MenuItemRequest request) {
        MenuItem item = new MenuItem();
        item.setRestaurantId(mine(ownerEmail).getId());
        apply(item, request);
        return menu.save(item);
    }

    @Transactional
    public MenuItem updateItem(String ownerEmail, Long itemId, MenuItemRequest request) {
        MenuItem item = ownedItem(ownerEmail, itemId);
        apply(item, request);
        return item;
    }

    @Transactional
    public MenuItem setAvailable(String ownerEmail, Long itemId, boolean available) {
        MenuItem item = ownedItem(ownerEmail, itemId);
        item.setAvailable(available);
        return item;
    }

    @Transactional
    public void deleteItem(String ownerEmail, Long itemId) {
        menu.delete(ownedItem(ownerEmail, itemId));
    }

    private MenuItem ownedItem(String ownerEmail, Long itemId) {
        Long restaurantId = mine(ownerEmail).getId();
        return menu.findById(itemId)
                .filter(item -> item.getRestaurantId().equals(restaurantId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Menu item not found"));
    }

    private void apply(MenuItem item, MenuItemRequest request) {
        item.setName(request.name().trim());
        item.setDescription(request.description() == null ? null : request.description().trim());
        item.setCategory(request.category().trim());
        item.setPrice(request.price());
        item.setVeg(request.veg());
        item.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim());
    }

    // ---- admin ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AdminRow> adminList() {
        return restaurants.findAll().stream()
                .sorted(Comparator.comparing(Restaurant::getId).reversed())
                .map(r -> new AdminRow(r.getId(), r.getName(), r.getCuisine(), r.getArea(), r.getOwnerEmail(),
                        r.getRating(), r.getRatingCount(), r.isOpenNow(), r.isActive()))
                .toList();
    }

    @Transactional
    public Restaurant setActive(Long id, boolean active) {
        Restaurant restaurant = get(id);
        restaurant.setActive(active);
        return restaurant;
    }

    @Transactional
    public Restaurant create(NewRestaurant request) {
        String owner = request.ownerEmail().trim().toLowerCase();
        if (restaurants.findByOwnerEmailIgnoreCase(owner).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That owner already has a restaurant");
        }
        Restaurant restaurant = new Restaurant();
        restaurant.setName(request.name().trim());
        restaurant.setCuisine(request.cuisine().trim());
        restaurant.setArea(request.area().trim());
        restaurant.setAddress(request.address().trim());
        restaurant.setDescription(request.description());
        restaurant.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank() ? null : request.imageUrl().trim());
        restaurant.setOwnerEmail(owner);
        restaurant.setDeliveryMinutes(request.deliveryMinutes());
        restaurant.setDeliveryFee(request.deliveryFee());
        restaurant.setMinOrder(request.minOrder());
        restaurant.setPureVeg(request.pureVeg());
        return restaurants.save(restaurant);
    }

    // ---- internal -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public InternalRestaurant internalView(Long id) {
        Restaurant r = get(id);
        return new InternalRestaurant(r.getId(), r.getName(), r.getAddress(), r.getArea(), r.getOwnerEmail(),
                r.isOpenNow(), r.isActive(), r.getDeliveryFee(), r.getMinOrder(),
                menu.findByRestaurantIdOrderByIdAsc(id));
    }

    @Transactional
    public void addRating(Long id, int rating) {
        Restaurant r = get(id);
        double total = r.getRating() * r.getRatingCount() + rating;
        r.setRatingCount(r.getRatingCount() + 1);
        r.setRating(Math.round(total / r.getRatingCount() * 10) / 10.0);
    }

    private Restaurant get(Long id) {
        return restaurants.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
    }
}
