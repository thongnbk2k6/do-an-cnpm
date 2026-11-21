package com.example.backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.PaymentType;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByProviderReference(String providerReference);

    List<Payment> findByOrder_IdOrderByCreatedAtDesc(UUID orderId);

    Optional<Payment> findFirstByOrder_IdAndTypeOrderByCreatedAtDescIdDesc(UUID orderId, PaymentType type);

    Optional<Payment> findByOrder_IdAndTypeAndStatus(UUID orderId, PaymentType type, PaymentStatus status);

    Optional<Payment> findByOrder_IdAndTypeAndAppliedToOrderTrue(UUID orderId, PaymentType type);
}
