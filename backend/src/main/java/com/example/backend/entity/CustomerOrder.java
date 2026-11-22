package com.example.backend.entity;
import jakarta.persistence.*;
import java.time.Instant;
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
    protected CustomerOrder() {}
    public CustomerOrder(Customer customer, long total, String recipientName, String phone, String street, String ward, String province) {
        this.id = UUID.randomUUID(); this.customer = customer; this.total = total; this.status = OrderStatus.CONFIRMED;
        this.recipientName = recipientName; this.phone = phone; this.street = street;
        this.ward = ward; this.province = province; this.createdAt = Instant.now();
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
    public void setReservedUntil(Instant reservedUntil) { this.reservedUntil = reservedUntil; }
    public void applyPromotion(Promotion promotion) { this.promotion = promotion; }
    /** Nhân viên xử lý đơn (quan hệ Processes). */
    public void assignStaff(Staff staff) { this.staff = staff; }
    public void transitionTo(OrderStatus next) { status = next; }
}
