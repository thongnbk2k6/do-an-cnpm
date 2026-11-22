package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** Subtype Customer của User (chuyên biệt hóa toàn phần, loại trừ). Chỉ Customer mới có giỏ hàng, đơn hàng, build. */
@Entity
@Table(name = "customers")
public class Customer {
    @Id
    @Column(name = "user_id")
    private UUID id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    /** Luôn là CUSTOMER; cùng user_id tạo khóa ngoại (user_id, role) -> users(id, role) để ép tính loại trừ. */
    @Column(nullable = false, updatable = false, length = 20)
    private String role = Role.CUSTOMER.name();

    @Column(length = 30)
    private String phone;

    protected Customer() {}

    public Customer(User user, String phone) {
        if (user.getRole() != Role.CUSTOMER) throw new IllegalArgumentException("User is not a customer");
        this.user = user;
        this.phone = phone;
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}
