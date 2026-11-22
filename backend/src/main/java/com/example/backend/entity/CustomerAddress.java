package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** Thuộc tính đa trị, phức hợp "addresses" của Customer. */
@Entity
@Table(name = "customer_addresses")
public class CustomerAddress {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false)
    private String street;

    @Column(nullable = false, length = 120)
    private String ward;

    @Column(nullable = false, length = 120)
    private String province;

    protected CustomerAddress() {}

    public CustomerAddress(Customer customer, String street, String ward, String province) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.street = street;
        this.ward = ward;
        this.province = province;
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public String getStreet() { return street; }
    public String getWard() { return ward; }
    public String getProvince() { return province; }
}
