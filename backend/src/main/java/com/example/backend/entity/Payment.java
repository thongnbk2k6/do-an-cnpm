package com.example.backend.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentType type;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false)
    private long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_payment_id")
    private Payment originalPayment;

    @Column(name = "provider_reference", length = 64)
    private String providerReference;

    @Column(name = "provider_order_id", length = 128)
    private String providerOrderId;

    @Column(name = "provider_transaction_id", length = 128)
    private String providerTransactionId;

    @Column(name = "applied_to_order", nullable = false)
    private boolean appliedToOrder;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected Payment() {}

    public static Payment pendingSepay(CustomerOrder order, Instant now) {
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT
                || !"SEPAY".equals(order.getPaymentMethod())) {
            throw new IllegalArgumentException("Expected a pending SePay order");
        }

        Payment payment = new Payment();
        payment.id = UUID.randomUUID();
        payment.order = order;
        payment.type = PaymentType.PAYMENT;
        payment.method = "SEPAY";
        payment.amount = order.getTotal();
        payment.status = PaymentStatus.PENDING;
        payment.providerReference = "SPB_" + payment.id.toString().replace("-", "");
        payment.createdAt = Objects.requireNonNull(now, "createdAt");
        return payment;
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrderId() {
        return order.getId();
    }

    public long getAmount() {
        return amount;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public boolean isAppliedToOrder() {
        return appliedToOrder;
    }
}
