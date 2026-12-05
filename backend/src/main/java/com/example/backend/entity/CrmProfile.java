package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Hồ sơ CRM của một khách (1-1 với customers): giai đoạn vòng đời, đồng ý nhận email, nhân viên phụ trách. */
@Entity
@Table(name = "crm_profiles")
public class CrmProfile {
    @Id
    @Column(name = "customer_id")
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "lifecycle_stage", nullable = false, length = 20)
    private LifecycleStage stage;

    @Column(name = "marketing_opt_in", nullable = false)
    private boolean marketingOptIn;

    @Column(name = "marketing_opt_in_at")
    private Instant marketingOptInAt;

    @Column(name = "assigned_staff_id")
    private UUID assignedStaffId;

    @Column(name = "order_count", nullable = false)
    private int orderCount;

    @Column(name = "last_order_at")
    private Instant lastOrderAt;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @Column(name = "stage_changed_at", nullable = false)
    private Instant stageChangedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CrmProfile() {}

    public CrmProfile(UUID customerId, Instant now) {
        this.customerId = Objects.requireNonNull(customerId, "customerId");
        this.stage = LifecycleStage.LEAD;
        this.stageChangedAt = now;
        this.createdAt = now;
    }

    /** Ghi số liệu mới nhất và giai đoạn tương ứng; chỉ đổi stageChangedAt khi giai đoạn thật sự đổi. */
    public void applySnapshot(int orderCount, Instant lastOrderAt, Instant lastActivityAt,
                              LifecycleStage stage, Instant now) {
        this.orderCount = orderCount;
        this.lastOrderAt = lastOrderAt;
        this.lastActivityAt = lastActivityAt;
        if (this.stage != stage) {
            this.stage = stage;
            this.stageChangedAt = now;
        }
    }

    public void touchActivity(Instant at) {
        if (lastActivityAt == null || at.isAfter(lastActivityAt)) lastActivityAt = at;
    }

    /** Khách bật / tắt nhận email gợi ý & ưu đãi. Ghi thời điểm bật để làm bằng chứng đồng ý. */
    public void setMarketingOptIn(boolean optIn, Instant now) {
        if (optIn && !marketingOptIn) marketingOptInAt = now;
        if (!optIn) marketingOptInAt = null;
        marketingOptIn = optIn;
    }

    /** null = bỏ phân công. */
    public void assignTo(UUID staffId) { this.assignedStaffId = staffId; }

    public UUID getCustomerId() { return customerId; }
    public LifecycleStage getStage() { return stage; }
    public boolean isMarketingOptIn() { return marketingOptIn; }
    public Instant getMarketingOptInAt() { return marketingOptInAt; }
    public UUID getAssignedStaffId() { return assignedStaffId; }
    public int getOrderCount() { return orderCount; }
    public Instant getLastOrderAt() { return lastOrderAt; }
    public Instant getLastActivityAt() { return lastActivityAt; }
    public Instant getStageChangedAt() { return stageChangedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
