package com.example.backend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.backend.entity.Payment;
import com.example.backend.entity.PaymentStatus;
import com.example.backend.entity.PaymentType;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    Optional<Payment> findByProviderReference(String providerReference);

    @Query("select p.order.id from Payment p where p.providerReference = :reference")
    Optional<UUID> findOrderIdByProviderReference(@Param("reference") String reference);

    @Query("select p.order.id from Payment p where p.id = :paymentId")
    Optional<UUID> findOrderIdByPaymentId(@Param("paymentId") UUID paymentId);

    Optional<Payment> findByProviderTransactionId(String providerTransactionId);

    List<Payment> findByOrder_IdOrderByCreatedAtDesc(UUID orderId);

    Optional<Payment> findFirstByOrder_IdAndTypeOrderByCreatedAtDescIdDesc(UUID orderId, PaymentType type);

    Optional<Payment> findByOrder_IdAndTypeAndStatus(UUID orderId, PaymentType type, PaymentStatus status);

    Optional<Payment> findByOrder_IdAndTypeAndAppliedToOrderTrue(UUID orderId, PaymentType type);

    boolean existsByRefundEvidenceRef(String refundEvidenceRef);

    Optional<Payment> findByOriginalPayment_IdAndTypeAndStatus(UUID originalPaymentId, PaymentType type,
                                                               PaymentStatus status);
}
