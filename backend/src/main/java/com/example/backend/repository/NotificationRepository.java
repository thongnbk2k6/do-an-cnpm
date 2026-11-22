package com.example.backend.repository;

import com.example.backend.entity.Notification;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    Page<Notification> findByCustomerId(UUID customerId, Pageable pageable);

    List<Notification> findByStatus(Notification.Status status);
}
