package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Promotion Applies Order (1 - N). */
@Entity
@Table(name = "promotions")
public class Promotion {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(name = "discount_value", nullable = false)
    private long discountValue;

    @Column(name = "usage_limit")
    private Integer usageLimit;

    @Column(name = "valid_until")
    private Instant validUntil;

    protected Promotion() {}

    public Promotion(String code, long discountValue, Integer usageLimit, Instant validUntil) {
        this.id = UUID.randomUUID();
        this.code = code;
        this.discountValue = discountValue;
        this.usageLimit = usageLimit;
        this.validUntil = validUntil;
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public long getDiscountValue() { return discountValue; }
    public Integer getUsageLimit() { return usageLimit; }
    public Instant getValidUntil() { return validUntil; }

    public boolean isValidAt(Instant time) { return validUntil == null || !time.isAfter(validUntil); }

    public void setDiscountValue(long discountValue) { this.discountValue = discountValue; }
    public void setUsageLimit(Integer usageLimit) { this.usageLimit = usageLimit; }
    public void setValidUntil(Instant validUntil) { this.validUntil = validUntil; }
}
