package com.plateful.delivery.repo;

import com.plateful.delivery.model.DeliveryTask;
import com.plateful.delivery.model.TaskStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DeliveryTaskRepository extends JpaRepository<DeliveryTask, Long> {

    Optional<DeliveryTask> findByOrderId(Long orderId);

    List<DeliveryTask> findByStatusOrderByIdAsc(TaskStatus status);

    List<DeliveryTask> findByPartnerEmailIgnoreCaseOrderByIdDesc(String partnerEmail);

    long countByPartnerEmailIgnoreCaseAndStatusIn(String partnerEmail, Collection<TaskStatus> statuses);

    List<DeliveryTask> findAllByOrderByIdDesc(Pageable pageable);
}
