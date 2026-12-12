package com.plateful.order.repo;

import com.plateful.order.model.FoodOrder;
import com.plateful.order.model.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface FoodOrderRepository extends JpaRepository<FoodOrder, Long> {

    List<FoodOrder> findByUserIdOrderByIdDesc(Long userId);

    List<FoodOrder> findByRestaurantOwnerEmailIgnoreCaseOrderByIdDesc(String ownerEmail);

    List<FoodOrder> findByStatusOrderByIdDesc(OrderStatus status, Pageable pageable);

    List<FoodOrder> findByCreatedAtAfter(Instant since);

    @Query("select o.status, count(o) from FoodOrder o group by o.status")
    List<Object[]> countByStatus();

    @Query("select coalesce(sum(o.total), 0L) from FoodOrder o where o.status = :status")
    Long revenueFor(@Param("status") OrderStatus status);

    @Query("select o.restaurantName, count(o) from FoodOrder o where o.status <> :excluded "
            + "group by o.restaurantName order by count(o) desc")
    List<Object[]> topRestaurants(@Param("excluded") OrderStatus excluded, Pageable pageable);
}
