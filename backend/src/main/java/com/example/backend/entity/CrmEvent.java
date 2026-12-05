package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Một hành vi của khách với một sản phẩm (tracking). Bản ghi chỉ thêm, không sửa:
 * việc gắn customer_id khi khách đăng nhập làm bằng một câu UPDATE hàng loạt trong repository.
 */
@Entity
@Table(name = "crm_events")
public class CrmEvent {
    @Id
    private UUID id;

    @Column(name = "anonymous_id", nullable = false, length = 64, updatable = false)
    private String anonymousId;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 20, updatable = false)
    private CrmEventType eventType;

    @Column(name = "dwell_seconds", updatable = false)
    private Integer dwellSeconds;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    protected CrmEvent() {}

    public CrmEvent(String anonymousId, UUID customerId, UUID productId,
                    CrmEventType eventType, Integer dwellSeconds, Instant now) {
        this.id = UUID.randomUUID();
        this.anonymousId = Objects.requireNonNull(anonymousId, "anonymousId");
        this.customerId = customerId;                                   // null = khách chưa đăng nhập
        this.productId = Objects.requireNonNull(productId, "productId");
        this.eventType = Objects.requireNonNull(eventType, "eventType");
        if (dwellSeconds != null && dwellSeconds < 0) {
            throw new IllegalArgumentException("dwellSeconds must be >= 0");
        }
        this.dwellSeconds = dwellSeconds;
        this.occurredAt = Objects.requireNonNull(now, "now");
    }

    public UUID getId() { return id; }
    public String getAnonymousId() { return anonymousId; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProductId() { return productId; }
    public CrmEventType getEventType() { return eventType; }
    public Integer getDwellSeconds() { return dwellSeconds; }
    public Instant getOccurredAt() { return occurredAt; }
}
