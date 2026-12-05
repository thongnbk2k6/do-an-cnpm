package com.example.backend.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Điểm quan tâm của một khách với một sản phẩm. Chỉ đọc qua JPA:
 * cộng điểm / giảm điểm làm bằng câu SQL hàng loạt trong CustomerProductInterestRepository (upsert, tránh tranh chấp).
 */
@Entity
@Table(name = "customer_product_interest")
@IdClass(CustomerProductInterest.Key.class)
public class CustomerProductInterest {
    @Id
    @Column(name = "customer_id")
    private UUID customerId;

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal score;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CustomerProductInterest() {}

    public UUID getCustomerId() { return customerId; }
    public UUID getProductId() { return productId; }
    public BigDecimal getScore() { return score; }
    public Instant getLastEventAt() { return lastEventAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    /** Khoá chính kép (customer_id, product_id). */
    public record Key(UUID customerId, UUID productId) implements Serializable {
        public Key() { this(null, null); }
    }
}
