package com.example.backend.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Khách theo dõi một sản phẩm. Bỏ theo dõi chỉ ghi unwatchedAt (giữ lịch sử); theo dõi lại thì mở lại dòng cũ. */
@Entity
@Table(name = "product_watches")
@IdClass(ProductWatch.Key.class)
public class ProductWatch {
    @Id
    @Column(name = "customer_id")
    private UUID customerId;

    @Id
    @Column(name = "product_id")
    private UUID productId;

    @Column(name = "watched_at", nullable = false)
    private Instant watchedAt;

    @Column(name = "watched_price", nullable = false)
    private long watchedPrice;

    @Column(name = "unwatched_at")
    private Instant unwatchedAt;

    protected ProductWatch() {}

    public ProductWatch(UUID customerId, UUID productId, long price, Instant now) {
        this.customerId = Objects.requireNonNull(customerId);
        this.productId = Objects.requireNonNull(productId);
        this.watchedPrice = price;
        this.watchedAt = now;
    }

    public boolean isActive() { return unwatchedAt == null; }

    /** Theo dõi lại sau khi đã bỏ: tính từ giá và thời điểm hiện tại. */
    public void rewatch(long price, Instant now) {
        if (isActive()) return;
        this.unwatchedAt = null;
        this.watchedPrice = price;
        this.watchedAt = now;
    }

    public void unwatch(Instant now) {
        if (isActive()) this.unwatchedAt = now;
    }

    public UUID getCustomerId() { return customerId; }
    public UUID getProductId() { return productId; }
    public Instant getWatchedAt() { return watchedAt; }
    public long getWatchedPrice() { return watchedPrice; }
    public Instant getUnwatchedAt() { return unwatchedAt; }

    public record Key(UUID customerId, UUID productId) implements Serializable {
        public Key() { this(null, null); }
    }
}
