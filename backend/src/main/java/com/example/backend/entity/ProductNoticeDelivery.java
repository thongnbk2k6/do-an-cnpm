package com.example.backend.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Một khách đã được gửi một thông báo (kèm id email trong email_outbox). Khoá kép chống gửi trùng. */
@Entity
@Table(name = "product_notice_deliveries")
@IdClass(ProductNoticeDelivery.Key.class)
public class ProductNoticeDelivery {
    @Id
    @Column(name = "notice_id")
    private UUID noticeId;

    @Id
    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "email_id")
    private UUID emailId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ProductNoticeDelivery() {}

    public ProductNoticeDelivery(UUID noticeId, UUID customerId, UUID emailId, Instant now) {
        this.noticeId = noticeId;
        this.customerId = customerId;
        this.emailId = emailId;
        this.createdAt = now;
    }

    public UUID getNoticeId() { return noticeId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getEmailId() { return emailId; }
    public Instant getCreatedAt() { return createdAt; }

    public record Key(UUID noticeId, UUID customerId) implements Serializable {
        public Key() { this(null, null); }
    }
}
