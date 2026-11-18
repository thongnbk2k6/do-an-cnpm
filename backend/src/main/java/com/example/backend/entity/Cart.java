package com.example.backend.entity;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name = "carts")
public class Cart {
    @Id private UUID id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id", nullable = false, unique = true) private User user;
    protected Cart() {}
    public Cart(User user) { this.id = UUID.randomUUID(); this.user = user; }
    public UUID getId() { return id; }
}
