package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** Order Paid_by Payment (1 - N). REFUND tham chiếu giao dịch gốc qua originalPayment. */
@Entity
@Table(name = "payments")
public class Payment {
    public enum Type { PAYMENT, REFUND }
    public enum Status { PENDING, PAID, FAILED, REFUNDED }

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Column(nullable = false, length = 20)
    private String method;

    @Column(nullable = false)
    private long amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "original_payment_id")
    private Payment originalPayment;

    @Column(name = "provider_reference")
    private String providerReference;

    protected Payment() {}

    public Payment(CustomerOrder order, Type type, String method, long amount, Status status, Payment originalPayment) {
        if (type == Type.REFUND && originalPayment == null) throw new IllegalArgumentException("Refund requires the original payment");
        this.id = UUID.randomUUID();
        this.order = order;
        this.type = type;
        this.method = method;
        this.amount = amount;
        this.status = status;
        this.originalPayment = originalPayment;
    }

    public static Payment cashOnDelivery(CustomerOrder order) {
        return new Payment(order, Type.PAYMENT, "COD", order.getTotal(), Status.PENDING, null);
    }

    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public Type getType() { return type; }
    public String getMethod() { return method; }
    public long getAmount() { return amount; }
    public Status getStatus() { return status; }
    public Payment getOriginalPayment() { return originalPayment; }
    public String getProviderReference() { return providerReference; }

    public void setStatus(Status status) { this.status = status; }
    public void setProviderReference(String providerReference) { this.providerReference = providerReference; }
}
