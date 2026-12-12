package com.plateful.order.service;

import com.plateful.order.client.DeliveryClient;
import com.plateful.order.client.PaymentClient;
import com.plateful.order.client.RestaurantClient;
import com.plateful.order.model.FoodOrder;
import com.plateful.order.model.OrderEvent;
import com.plateful.order.model.OrderItem;
import com.plateful.order.model.OrderStatus;
import com.plateful.order.repo.FoodOrderRepository;
import com.plateful.order.repo.OrderEventRepository;
import com.plateful.order.web.Dtos.DayStat;
import com.plateful.order.web.Dtos.DeliveryEvent;
import com.plateful.order.web.Dtos.Line;
import com.plateful.order.web.Dtos.NamedCount;
import com.plateful.order.web.Dtos.OrderDetail;
import com.plateful.order.web.Dtos.PlaceOrderRequest;
import com.plateful.order.web.Dtos.RatingRequest;
import com.plateful.order.web.Dtos.Stats;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static com.plateful.order.model.OrderStatus.ACCEPTED;
import static com.plateful.order.model.OrderStatus.CANCELLED;
import static com.plateful.order.model.OrderStatus.DELIVERED;
import static com.plateful.order.model.OrderStatus.PICKED_UP;
import static com.plateful.order.model.OrderStatus.PLACED;
import static com.plateful.order.model.OrderStatus.PREPARING;
import static com.plateful.order.model.OrderStatus.READY_FOR_PICKUP;
import static com.plateful.order.model.OrderStatus.REJECTED;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    /** What a restaurant is allowed to do next, depending on where the order currently is. */
    private static final Map<OrderStatus, Set<OrderStatus>> RESTAURANT_FLOW = Map.of(
            PLACED, Set.of(ACCEPTED, REJECTED),
            ACCEPTED, Set.of(PREPARING),
            PREPARING, Set.of(READY_FOR_PICKUP));

    private final FoodOrderRepository orders;
    private final OrderEventRepository events;
    private final RestaurantClient restaurants;
    private final PaymentClient payments;
    private final DeliveryClient delivery;

    public OrderService(FoodOrderRepository orders, OrderEventRepository events, RestaurantClient restaurants,
                        PaymentClient payments, DeliveryClient delivery) {
        this.orders = orders;
        this.events = events;
        this.restaurants = restaurants;
        this.payments = payments;
        this.delivery = delivery;
    }

    // ---- customer -------------------------------------------------------------------------

    @Transactional
    public FoodOrder place(Long userId, String customerName, PlaceOrderRequest request) {
        RestaurantClient.Restaurant restaurant = restaurants.find(request.restaurantId());
        if (!restaurant.active() || !restaurant.openNow()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, restaurant.name() + " isn't taking orders right now");
        }

        Map<Long, RestaurantClient.MenuItem> menu = restaurant.menu().stream()
                .collect(Collectors.toMap(RestaurantClient.MenuItem::id, Function.identity()));

        FoodOrder order = new FoodOrder();
        int subtotal = 0;
        for (Line line : request.items()) {
            RestaurantClient.MenuItem item = menu.get(line.menuItemId());
            if (item == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An item in your cart is no longer on the menu");
            }
            if (!item.available()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, item.name() + " is currently unavailable");
            }
            OrderItem orderItem = new OrderItem();
            orderItem.setMenuItemId(item.id());
            orderItem.setName(item.name());
            orderItem.setPrice(item.price());
            orderItem.setQuantity(line.quantity());
            orderItem.setVeg(item.veg());
            order.getItems().add(orderItem);
            subtotal += item.price() * line.quantity();
        }
        if (subtotal < restaurant.minOrder()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The minimum order for " + restaurant.name() + " is \u20B9" + restaurant.minOrder());
        }

        order.setUserId(userId);
        order.setCustomerName(customerName);
        order.setCustomerPhone(request.phone());
        order.setRestaurantId(restaurant.id());
        order.setRestaurantName(restaurant.name());
        order.setRestaurantAddress(restaurant.address());
        order.setRestaurantOwnerEmail(restaurant.ownerEmail());
        order.setSubtotal(subtotal);
        order.setDeliveryFee(restaurant.deliveryFee());
        order.setTax(Pricing.taxFor(subtotal));
        order.setTotal(subtotal + order.getDeliveryFee() + order.getTax());
        order.setPaymentMethod(request.paymentMethod());
        order.setDeliveryAddress(request.address().trim());
        order.setNote(request.note() == null || request.note().isBlank() ? null : request.note().trim());
        order.setStatus(PLACED);
        orders.save(order);
        events.save(new OrderEvent(order.getId(), PLACED));

        PaymentClient.PaymentResult payment = payments.create(order.getId(), userId, order.getTotal(),
                request.paymentMethod(), request.cardLast4());
        order.setPaymentStatus(payment == null ? null : payment.status());
        return order;
    }

    @Transactional(readOnly = true)
    public List<FoodOrder> mine(Long userId) {
        return orders.findByUserIdOrderByIdDesc(userId);
    }

    @Transactional
    public OrderDetail detail(Long userId, Long id) {
        FoodOrder order = owned(userId, id);
        quietly(() -> {
            String status = payments.statusOf(id);
            if (status != null) {
                order.setPaymentStatus(status);
            }
        });
        return new OrderDetail(order, events.findByOrderIdOrderByIdAsc(id));
    }

    @Transactional
    public FoodOrder cancel(Long userId, Long id) {
        FoodOrder order = owned(userId, id);
        if (order.getStatus() != PLACED && order.getStatus() != ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This order can't be cancelled any more because the restaurant has started preparing it");
        }
        boolean hadDeliveryTask = order.getStatus() == ACCEPTED;
        move(order, CANCELLED);
        if (hadDeliveryTask) {
            quietly(() -> delivery.cancelTask(id));
        }
        quietly(() -> order.setPaymentStatus(payments.cancel(id)));
        return order;
    }

    @Transactional
    public FoodOrder rate(Long userId, Long id, RatingRequest request) {
        FoodOrder order = owned(userId, id);
        if (order.getStatus() != DELIVERED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You can rate an order once it has been delivered");
        }
        if (order.getRating() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You've already rated this order");
        }
        order.setRating(request.rating());
        order.setReview(request.review() == null || request.review().isBlank() ? null : request.review().trim());
        quietly(() -> restaurants.rate(order.getRestaurantId(), request.rating()));
        return order;
    }

    // ---- restaurant panel -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<FoodOrder> forRestaurant(String ownerEmail) {
        return orders.findByRestaurantOwnerEmailIgnoreCaseOrderByIdDesc(ownerEmail);
    }

    @Transactional
    public FoodOrder restaurantUpdate(String ownerEmail, Long id, OrderStatus next) {
        FoodOrder order = orders.findById(id)
                .filter(found -> ownerEmail.equalsIgnoreCase(found.getRestaurantOwnerEmail()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        if (!RESTAURANT_FLOW.getOrDefault(order.getStatus(), Set.of()).contains(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This order can't move from " + label(order.getStatus()) + " to " + label(next));
        }
        if (next == ACCEPTED) {
            delivery.createTask(new DeliveryClient.TaskRequest(order.getId(), order.getUserId(), order.getCustomerName(),
                    order.getCustomerPhone(), order.getRestaurantName(), order.getRestaurantAddress(),
                    order.getDeliveryAddress(), order.getTotal(),
                    "COD".equals(order.getPaymentMethod()) ? order.getTotal() : 0));
        }
        move(order, next);
        if (next == REJECTED) {
            quietly(() -> order.setPaymentStatus(payments.cancel(id)));
        }
        return order;
    }

    // ---- delivery callbacks ---------------------------------------------------------------

    @Transactional
    public FoodOrder deliveryEvent(Long id, DeliveryEvent event) {
        FoodOrder order = orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        switch (event.event()) {
            case "ASSIGNED" -> {
                if (order.getStatus() == CANCELLED || order.getStatus() == REJECTED) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "This order has been cancelled");
                }
                order.setPartnerName(event.partnerName());
                order.setPartnerPhone(event.partnerPhone());
            }
            case "PICKED_UP" -> {
                if (order.getStatus() != READY_FOR_PICKUP) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "The restaurant hasn't marked this order ready yet");
                }
                move(order, PICKED_UP);
            }
            case "DELIVERED" -> {
                if (order.getStatus() != PICKED_UP) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "This order hasn't been picked up yet");
                }
                move(order, DELIVERED);
                if ("COD".equals(order.getPaymentMethod())) {
                    quietly(() -> payments.collected(id));
                    order.setPaymentStatus("COLLECTED");
                }
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown delivery event");
        }
        return order;
    }

    // ---- admin ----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<FoodOrder> all(OrderStatus status) {
        PageRequest page = PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "id"));
        if (status == null) {
            return orders.findAll(page).getContent();
        }
        return orders.findByStatusOrderByIdDesc(status, page);
    }

    @Transactional(readOnly = true)
    public Stats stats() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus status : OrderStatus.values()) {
            byStatus.put(status.name(), 0L);
        }
        for (Object[] row : orders.countByStatus()) {
            byStatus.put(row[0].toString(), (Long) row[1]);
        }
        long total = byStatus.values().stream().mapToLong(Long::longValue).sum();
        long delivered = byStatus.get(DELIVERED.name());
        long cancelled = byStatus.get(CANCELLED.name()) + byStatus.get(REJECTED.name());
        long active = total - delivered - cancelled;

        LocalDate today = LocalDate.now(ZONE);
        Instant since = today.minusDays(6).atStartOfDay(ZONE).toInstant();
        List<FoodOrder> recent = orders.findByCreatedAtAfter(since);
        List<DayStat> week = IntStream.rangeClosed(0, 6).mapToObj(i -> {
            LocalDate day = today.minusDays(6 - i);
            List<FoodOrder> ofDay = recent.stream()
                    .filter(o -> o.getCreatedAt().atZone(ZONE).toLocalDate().equals(day))
                    .toList();
            long revenue = ofDay.stream().filter(o -> o.getStatus() == DELIVERED).mapToLong(FoodOrder::getTotal).sum();
            return new DayStat(day.toString(), ofDay.size(), revenue);
        }).toList();

        List<NamedCount> top = orders.topRestaurants(CANCELLED, PageRequest.of(0, 5)).stream()
                .map(row -> new NamedCount((String) row[0], (Long) row[1]))
                .toList();

        return new Stats(total, delivered, cancelled, active, orders.revenueFor(DELIVERED),
                week.get(6).orders(), byStatus, top, week);
    }

    // ---- helpers --------------------------------------------------------------------------

    private FoodOrder owned(Long userId, Long id) {
        return orders.findById(id)
                .filter(order -> order.getUserId().equals(userId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    private void move(FoodOrder order, OrderStatus status) {
        order.setStatus(status);
        events.save(new OrderEvent(order.getId(), status));
    }

    private static String label(OrderStatus status) {
        return status.name().toLowerCase().replace('_', ' ');
    }

    /** For follow-up calls where the order itself has already been dealt with; we log and move on. */
    private void quietly(Runnable call) {
        try {
            call.run();
        } catch (RuntimeException e) {
            log.warn("Follow-up call failed: {}", e.getMessage());
        }
    }
}
