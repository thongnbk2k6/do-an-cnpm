package com.example.backend.entity;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
/**
 * Order: Customer Places (1 - N), Staff Processes (1 - N), Promotion Applies (1 - N).
 * shipping_address là thuộc tính phức hợp (recipient_name, phone, street, ward, province).
 * Trạng thái trước đó không lưu ở đây mà ở OrderStatusHistory.
 */
@Entity @Table(name = "customer_orders")
public class CustomerOrder {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false) private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "staff_id") private Staff staff;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "promotion_id") private Promotion promotion;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private OrderStatus status;
    @Column(nullable = false) private long total;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "reserved_until") private Instant reservedUntil;
    @Column(name = "recipient_name", nullable = false, length = 120) private String recipientName;
    @Column(nullable = false, length = 30) private String phone;
    @Column(nullable = false) private String street;
    @Column(nullable = false, length = 120) private String ward;
    @Column(nullable = false, length = 120) private String province;
    @Column(name = "checkout_key") private UUID checkoutKey;
    @Column(name = "payment_method", nullable = false, length = 20) private String paymentMethod;
    @Column(name = "delivered_at") private Instant deliveredAt;
    @Column(name = "completed_at") private Instant completedAt;

    protected CustomerOrder() {}
    
    public CustomerOrder(Customer customer, long total, String recipientName, String phone, String street, String ward, String province, Instant now) {
        this.id = UUID.randomUUID(); 
        this.customer = customer; 
        this.total = total; 
        this.status = OrderStatus.CONFIRMED;
        this.recipientName = recipientName; 
        this.phone = phone; 
        this.street = street;
        this.ward = ward; 
        this.province = province; 
        this.createdAt = Objects.requireNonNull(now, "createdAt");
        this.paymentMethod = "COD";
    }

    public static CustomerOrder pendingSepay(Customer customer, long total, String recipientName, String phone,
            String street, String ward, String province, Instant now, Instant reservedUntil, UUID checkoutKey) {
        CustomerOrder order = new CustomerOrder(customer, total, recipientName, phone, street, ward, province, now);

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
    public Customer getCustomer() { return customer; }
    public Staff getStaff() { return staff; }
    public Promotion getPromotion() { return promotion; }
    public OrderStatus getStatus() { return status; }
    public long getTotal() { return total; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getStreet() { return street; }
    public String getWard() { return ward; }
    public String getProvince() { return province; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getReservedUntil() { return reservedUntil; }
    public UUID getCheckoutKey() { return checkoutKey; }
    public String getPaymentMethod() { return paymentMethod; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setReservedUntil(Instant reservedUntil) { this.reservedUntil = reservedUntil; }
    public void applyPromotion(Promotion promotion) { this.promotion = promotion; }
    /** Nhân viên xử lý đơn (quan hệ Processes). */
    public void assignStaff(Staff staff) { this.staff = staff; }
    public void transitionTo(OrderStatus next) { status = next; }

    /** SHIPPING → DELIVERED, ghi thời điểm giao để job tự hoàn tất tính hạn. */
    public void markDelivered(Instant now) {
        if (status != OrderStatus.SHIPPING) throw new IllegalStateException("Order is not being shipped");
        deliveredAt = Objects.requireNonNull(now, "deliveredAt");
        status = OrderStatus.DELIVERED;
    }

    /** DELIVERED → COMPLETED (khách xác nhận hoặc hệ thống tự hoàn tất). */
    public void markCompleted(Instant now) {
        if (status != OrderStatus.DELIVERED) throw new IllegalStateException("Order has not been delivered");
        completedAt = Objects.requireNonNull(now, "completedAt");
        status = OrderStatus.COMPLETED;
    }
}
