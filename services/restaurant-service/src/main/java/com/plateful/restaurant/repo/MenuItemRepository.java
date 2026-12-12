package com.plateful.restaurant.repo;

import com.plateful.restaurant.model.MenuItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MenuItemRepository extends JpaRepository<MenuItem, Long> {

    List<MenuItem> findByRestaurantIdOrderByIdAsc(Long restaurantId);

    @Query("select m from MenuItem m where m.restaurantId in (select r.id from Restaurant r where r.active = true) and "
            + "(lower(m.name) like :p or lower(m.category) like :p or lower(m.description) like :p)")
    List<MenuItem> search(@Param("p") String pattern, Pageable pageable);
}
