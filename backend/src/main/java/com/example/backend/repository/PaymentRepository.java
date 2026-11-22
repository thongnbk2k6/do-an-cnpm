package com.example.backend.repository;

import com.example.backend.entity.Payment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findByOrderId(UUID orderId);

    Optional<Payment> findFirstByOrderIdAndType(UUID orderId, Payment.Type type);

    List<Payment> findByOrderIdInAndType(List<UUID> orderIds, Payment.Type type);
}
