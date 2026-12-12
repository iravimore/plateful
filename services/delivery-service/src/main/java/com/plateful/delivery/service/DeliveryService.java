package com.plateful.delivery.service;

import com.plateful.delivery.client.OrderClient;
import com.plateful.delivery.model.DeliveryPartner;
import com.plateful.delivery.model.DeliveryTask;
import com.plateful.delivery.model.TaskStatus;
import com.plateful.delivery.repo.DeliveryPartnerRepository;
import com.plateful.delivery.repo.DeliveryTaskRepository;
import com.plateful.delivery.web.Dtos.CreateTask;
import com.plateful.delivery.web.Dtos.LocationUpdate;
import com.plateful.delivery.web.Dtos.Me;
import com.plateful.delivery.web.Dtos.Track;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class DeliveryService {

    private static final int MAX_ACTIVE_DELIVERIES = 3;
    private static final List<TaskStatus> ACTIVE = List.of(TaskStatus.ACCEPTED, TaskStatus.PICKED_UP);

    private final DeliveryTaskRepository tasks;
    private final DeliveryPartnerRepository partners;
    private final OrderClient orders;

    public DeliveryService(DeliveryTaskRepository tasks, DeliveryPartnerRepository partners, OrderClient orders) {
        this.tasks = tasks;
        this.partners = partners;
        this.orders = orders;
    }

    // ---- called by the order service ------------------------------------------------------

    @Transactional
    public DeliveryTask createTask(CreateTask request) {
        return tasks.findByOrderId(request.orderId()).orElseGet(() -> {
            DeliveryTask task = new DeliveryTask();
            task.setOrderId(request.orderId());
            task.setCustomerId(request.customerId());
            task.setCustomerName(request.customerName());
            task.setCustomerPhone(request.customerPhone());
            task.setRestaurantName(request.restaurantName());
            task.setPickupAddress(request.pickupAddress());
            task.setDropAddress(request.dropAddress());
            task.setOrderTotal(request.orderTotal());
            task.setCashToCollect(request.cashToCollect());
            task.setStatus(TaskStatus.OPEN);
            return tasks.save(task);
        });
    }

    @Transactional
    public void cancelByOrder(Long orderId) {
        tasks.findByOrderId(orderId).ifPresent(task -> {
            if (task.getStatus() != TaskStatus.DELIVERED) {
                task.setStatus(TaskStatus.CANCELLED);
            }
        });
    }

    // ---- rider -----------------------------------------------------------------------------

    @Transactional
    public Me me(String email, String name) {
        DeliveryPartner partner = partner(email, name);
        partner.setLastSeenAt(Instant.now());
        long active = tasks.countByPartnerEmailIgnoreCaseAndStatusIn(email, ACTIVE);
        long completed = tasks.countByPartnerEmailIgnoreCaseAndStatusIn(email, List.of(TaskStatus.DELIVERED));
        return new Me(partner, active, completed);
    }

    @Transactional(readOnly = true)
    public List<DeliveryTask> openRequests() {
        return tasks.findByStatusOrderByIdAsc(TaskStatus.OPEN);
    }

    @Transactional(readOnly = true)
    public List<DeliveryTask> mine(String email) {
        return tasks.findByPartnerEmailIgnoreCaseOrderByIdDesc(email);
    }

    @Transactional
    public DeliveryTask accept(Long taskId, String email, String name) {
        DeliveryPartner partner = partner(email, name);
        if (partner.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your delivery account is on hold. Please contact support.");
        }
        if (tasks.countByPartnerEmailIgnoreCaseAndStatusIn(email, ACTIVE) >= MAX_ACTIVE_DELIVERIES) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Finish your current deliveries before taking more");
        }
        DeliveryTask task = find(taskId);
        if (task.getStatus() != TaskStatus.OPEN) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This request was already taken");
        }
        orders.send(task.getOrderId(), "ASSIGNED", partner.getName(), partner.getPhone());
        task.setStatus(TaskStatus.ACCEPTED);
        task.setPartnerEmail(partner.getEmail());
        task.setPartnerName(partner.getName());
        task.setPartnerPhone(partner.getPhone());
        task.setAcceptedAt(Instant.now());
        return task;
    }

    @Transactional
    public DeliveryTask pickUp(Long taskId, String email) {
        DeliveryTask task = ownedBy(taskId, email);
        if (task.getStatus() != TaskStatus.ACCEPTED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This order isn't waiting for pickup");
        }
        orders.send(task.getOrderId(), "PICKED_UP", task.getPartnerName(), task.getPartnerPhone());
        task.setStatus(TaskStatus.PICKED_UP);
        return task;
    }

    @Transactional
    public DeliveryTask deliver(Long taskId, String email) {
        DeliveryTask task = ownedBy(taskId, email);
        if (task.getStatus() != TaskStatus.PICKED_UP) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Pick the order up before marking it delivered");
        }
        orders.send(task.getOrderId(), "DELIVERED", task.getPartnerName(), task.getPartnerPhone());
        task.setStatus(TaskStatus.DELIVERED);
        task.setDeliveredAt(Instant.now());
        partners.findByEmailIgnoreCase(email).ifPresent(p -> p.setTotalDeliveries(p.getTotalDeliveries() + 1));
        return task;
    }

    @Transactional
    public DeliveryTask updateLocation(Long taskId, String email, LocationUpdate location) {
        DeliveryTask task = ownedBy(taskId, email);
        if (!ACTIVE.contains(task.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This delivery is no longer active");
        }
        task.setLat(location.lat());
        task.setLng(location.lng());
        task.setLocationUpdatedAt(Instant.now());
        return task;
    }

    // ---- customer --------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Track track(Long orderId, Long customerId) {
        DeliveryTask task = tasks.findByOrderId(orderId)
                .filter(t -> customerId.equals(t.getCustomerId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No delivery yet for this order"));
        return new Track(task.getStatus().name(), task.getPartnerName(), task.getPartnerPhone(),
                task.getLat(), task.getLng(), task.getLocationUpdatedAt());
    }

    // ---- admin -----------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<DeliveryPartner> allPartners() {
        return partners.findAll();
    }

    @Transactional
    public DeliveryPartner setBlocked(Long id, boolean blocked) {
        DeliveryPartner partner = partners.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery partner not found"));
        partner.setBlocked(blocked);
        return partner;
    }

    @Transactional(readOnly = true)
    public List<DeliveryTask> recentTasks() {
        return tasks.findAllByOrderByIdDesc(PageRequest.of(0, 200));
    }

    // ---- helpers ---------------------------------------------------------------------------

    private DeliveryPartner partner(String email, String name) {
        return partners.findByEmailIgnoreCase(email).orElseGet(() -> {
            DeliveryPartner created = new DeliveryPartner();
            created.setEmail(email.toLowerCase());
            created.setName(name);
            created.setVehicle("Motorbike");
            return partners.save(created);
        });
    }

    private DeliveryTask find(Long id) {
        return tasks.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery request not found"));
    }

    private DeliveryTask ownedBy(Long taskId, String email) {
        DeliveryTask task = find(taskId);
        if (task.getPartnerEmail() == null || !task.getPartnerEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Delivery not found");
        }
        return task;
    }
}
