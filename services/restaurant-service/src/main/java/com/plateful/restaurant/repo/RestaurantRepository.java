package com.plateful.restaurant.repo;

import com.plateful.restaurant.model.Restaurant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RestaurantRepository extends JpaRepository<Restaurant, Long> {

    List<Restaurant> findByActiveTrue();

    Optional<Restaurant> findByOwnerEmailIgnoreCase(String ownerEmail);

    @Query("select distinct r.cuisine from Restaurant r where r.active = true order by r.cuisine")
    List<String> activeCuisines();

    @Query("select r from Restaurant r where r.active = true and "
            + "(lower(r.name) like :p or lower(r.cuisine) like :p or lower(r.area) like :p)")
    List<Restaurant> search(@Param("p") String pattern);
}
