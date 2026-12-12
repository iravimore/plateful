package com.plateful.restaurant.config;

import com.plateful.restaurant.model.MenuItem;
import com.plateful.restaurant.model.Restaurant;
import com.plateful.restaurant.repo.MenuItemRepository;
import com.plateful.restaurant.repo.RestaurantRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads the starting catalogue from the text files under resources/seed:
 * restaurants.txt, menus.txt (dishes per cuisine) and images.txt (photo ids per cuisine).
 */
@Component
public class CatalogSeeder implements ApplicationRunner {

    private static final String PHOTO_URL = "https://images.unsplash.com/photo-%s?auto=format&fit=crop&w=%d&q=70";
    private static final String[] STREETS = {"MG Road", "Church Street", "80 Feet Road", "100 Feet Road", "Outer Ring Road",
            "Cunningham Road", "Residency Road", "Brigade Road", "Double Road", "Bannerghatta Road", "Hosur Road", "Sarjapur Road"};

    private record Dish(String category, String name, int price, boolean veg, String description) {
    }

    private final RestaurantRepository restaurants;
    private final MenuItemRepository menu;

    public CatalogSeeder(RestaurantRepository restaurants, MenuItemRepository menu) {
        this.restaurants = restaurants;
        this.menu = menu;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (restaurants.count() > 0) {
            return;
        }
        Map<String, List<String>> photos = readPhotos();
        Map<String, List<Dish>> dishes = readDishes();
        Map<String, Integer> seenPerCuisine = new HashMap<>();

        int index = 0;
        for (String line : lines("seed/restaurants.txt")) {
            String[] p = line.split("\\|");
            String cuisine = p[1].trim();
            boolean pureVeg = "Y".equals(p[8].trim());
            int nth = seenPerCuisine.merge(cuisine, 1, Integer::sum) - 1;
            List<String> pool = photos.getOrDefault(cuisine, List.of());

            Restaurant r = new Restaurant();
            r.setName(p[0].trim());
            r.setCuisine(cuisine);
            r.setArea(p[2].trim());
            r.setRating(Double.parseDouble(p[3]));
            r.setRatingCount(60 + (index * 53) % 540);
            r.setDeliveryMinutes(Integer.parseInt(p[4].trim()));
            r.setDeliveryFee(Integer.parseInt(p[5].trim()));
            r.setMinOrder(Integer.parseInt(p[6].trim()));
            r.setDescription(p[7].trim());
            r.setPureVeg(pureVeg);
            r.setAddress("No. %d, %s, %s, Bengaluru".formatted(10 + index * 7, STREETS[index % STREETS.length], r.getArea()));
            r.setOwnerEmail("owner%02d@plateful.in".formatted(index + 1));
            r.setImageUrl(pool.isEmpty() ? null : PHOTO_URL.formatted(pool.get(nth % pool.size()), 900));
            restaurants.save(r);

            menu.saveAll(menuFor(r, dishes.getOrDefault(cuisine, List.of()), pool, index, nth));
            index++;
        }
    }

    private List<MenuItem> menuFor(Restaurant r, List<Dish> all, List<String> pool, int index, int nth) {
        List<Dish> candidates = all.stream().filter(d -> !r.isPureVeg() || d.veg()).toList();
        List<MenuItem> items = new ArrayList<>();
        if (candidates.isEmpty()) {
            return items;
        }
        int count = Math.min(7, candidates.size());
        int start = (index * 3) % candidates.size();
        for (int j = 0; j < count; j++) {
            Dish dish = candidates.get((start + j) % candidates.size());
            MenuItem item = new MenuItem();
            item.setRestaurantId(r.getId());
            item.setCategory(dish.category());
            item.setName(dish.name());
            item.setDescription(dish.description());
            item.setVeg(dish.veg());
            item.setPrice(Math.max(20, dish.price() + ((index * 7) % 5 - 2) * 5));
            if (!pool.isEmpty()) {
                item.setImageUrl(PHOTO_URL.formatted(pool.get((nth + j + 1) % pool.size()), 400));
            }
            items.add(item);
        }
        return items;
    }

    private Map<String, List<String>> readPhotos() throws IOException {
        Map<String, List<String>> photos = new HashMap<>();
        for (String line : lines("seed/images.txt")) {
            String[] p = line.split("\\|");
            photos.put(p[0].trim(), Arrays.stream(p[1].split(",")).map(String::trim).toList());
        }
        return photos;
    }

    private Map<String, List<Dish>> readDishes() throws IOException {
        Map<String, List<Dish>> dishes = new LinkedHashMap<>();
        for (String line : lines("seed/menus.txt")) {
            String[] p = line.split("\\|");
            dishes.computeIfAbsent(p[0].trim(), k -> new ArrayList<>())
                    .add(new Dish(p[1].trim(), p[2].trim(), Integer.parseInt(p[3].trim()), "V".equals(p[4].trim()), p[5].trim()));
        }
        return dishes;
    }

    private List<String> lines(String path) throws IOException {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new ClassPathResource(path).getInputStream(), StandardCharsets.UTF_8))) {
            return reader.lines().map(String::trim).filter(l -> !l.isEmpty() && !l.startsWith("#")).toList();
        }
    }
}
