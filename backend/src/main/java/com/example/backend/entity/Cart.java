package com.example.backend.entity;
import jakarta.persistence.*;
import java.util.UUID;
/** Quan hệ Has: mỗi Customer có tối đa một Cart. */
@Entity @Table(name = "carts")
public class Cart {
    @Id private UUID id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id", nullable = false, unique = true) private Customer customer;
    protected Cart() {}
    public Cart(Customer customer) { this.id = UUID.randomUUID(); this.customer = customer; }
    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
}
