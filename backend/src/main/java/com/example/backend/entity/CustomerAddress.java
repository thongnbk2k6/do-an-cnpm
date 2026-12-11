package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** Thuộc tính đa trị, phức hợp "addresses" của Customer (sổ địa chỉ, FR-02). */
@Entity
@Table(name = "customer_addresses")
public class CustomerAddress {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(length = 60)
    private String label;

    @Column(name = "recipient_name", length = 120)
    private String recipientName;

    @Column(length = 30)
    private String phone;

    @Column(nullable = false)
    private String street;

    @Column(nullable = false, length = 120)
    private String ward;

    @Column(nullable = false, length = 120)
    private String province;

    @Column(name = "is_default", nullable = false)
    private boolean isDefault;

    protected CustomerAddress() {}

    public CustomerAddress(Customer customer, String street, String ward, String province) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.street = street;
        this.ward = ward;
        this.province = province;
    }

    public void update(String label, String recipientName, String phone, String street, String ward, String province) {
        this.label = label;
        this.recipientName = recipientName;
        this.phone = phone;
        this.street = street;
        this.ward = ward;
        this.province = province;
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public String getLabel() { return label; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getStreet() { return street; }
    public String getWard() { return ward; }
    public String getProvince() { return province; }
    public boolean isDefault() { return isDefault; }
    public void setDefault(boolean value) { this.isDefault = value; }
}
