package com.example.backend.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity @Table(name = "customer_orders")
public class CustomerOrder {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false) private User user;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private OrderStatus status;
    @Enumerated(EnumType.STRING) @Column(name = "previous_status", length = 40) private OrderStatus previousStatus;
    @Column(nullable = false) private long total;
    @Column(name = "payment_method", nullable = false, length = 20) private String paymentMethod;
    @Column(name = "recipient_name", nullable = false, length = 120) private String recipientName;
    @Column(nullable = false, length = 30) private String phone;
    @Column(nullable = false) private String street;
    @Column(nullable = false, length = 120) private String ward;
    @Column(nullable = false, length = 120) private String province;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "reserved_until") private Instant reservedUntil;
    @Column(name = "checkout_key") private UUID checkoutKey;

    protected CustomerOrder() {}

    public CustomerOrder(User user, long total, String recipientName, String phone, String street, String ward,
                         String province, Instant now) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.total = total; 
        this.status = OrderStatus.CONFIRMED;
        this.paymentMethod = "COD"; 
        this.recipientName = recipientName; 
        this.phone = phone; 
        this.street = street;
        this.ward = ward; 
        this.province = province; 
        this.createdAt = Objects.requireNonNull(now, "createdAt");
    }

    public static CustomerOrder pendingSepay(User user, long total, String recipientName, String phone,
            String street, String ward, String province, Instant now, Instant reservedUntil, UUID checkoutKey) {
        CustomerOrder order = new CustomerOrder(user, total, recipientName, phone, street, ward, province, now);

        if (total <= 0 || reservedUntil == null || !reservedUntil.isAfter(order.createdAt)) {
            throw new IllegalArgumentException("Invalid SePay order amount or reservation deadline");
        }

        order.paymentMethod = "SEPAY";
        order.status = OrderStatus.PENDING_PAYMENT;
        order.reservedUntil = reservedUntil;
        order.checkoutKey = Objects.requireNonNull(checkoutKey, "checkoutKey");
        return order;
    }

    public UUID getId() { return id; }
    public OrderStatus getStatus() { return status; }
    public OrderStatus getPreviousStatus() { return previousStatus; }
    public long getTotal() { return total; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getStreet() { return street; }
    public String getWard() { return ward; }
    public String getProvince() { return province; }
    public Instant getCreatedAt() { return createdAt; }
    public void requestCancellation() { previousStatus = status; status = OrderStatus.CANCEL_REQUESTED; }
    public void approveCancellation() { status = OrderStatus.CANCELLED; previousStatus = null; }
    public void rejectCancellation() { status = previousStatus; previousStatus = null; }
    public void transitionTo(OrderStatus next) { status = next; }
    public Instant getReservedUntil() { return reservedUntil; }
}
