package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Chiến dịch email gợi ý. Hệ thống tạo khi quét trigger; KHÔNG tự gửi.
 * Staff có quyền CRM_MARKETING bấm "Gửi tất cả" (→ SENT) hoặc "Bỏ qua" (→ DISMISSED).
 * Mỗi trigger (và mỗi sản phẩm với trigger giảm giá) chỉ có một chiến dịch đang chờ: lần quét sau cập nhật vào đó.
 * Trạng thái dùng chung enum với thông báo sản phẩm: PENDING_APPROVAL / SENT / DISMISSED.
 */
@Entity
@Table(name = "marketing_campaigns")
public class MarketingCampaign {
    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, length = 30, updatable = false)
    private CampaignTrigger trigger;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NoticeStatus status;

    @Column(name = "product_id", updatable = false)
    private UUID productId;

    @Column(name = "old_price") private Long oldPrice;
    @Column(name = "new_price") private Long newPrice;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(name = "eligible_count", nullable = false)
    private int eligibleCount;

    @Column(name = "suppressed_count", nullable = false)
    private int suppressedCount;

    @Column(name = "sent_count")
    private Integer sentCount;

    @Column(length = 1000)
    private String message;

    @Column(name = "decided_by")
    private UUID decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_note", length = 255)
    private String decisionNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected MarketingCampaign() {}

    private MarketingCampaign(CampaignTrigger trigger, UUID productId, String summary, Instant now) {
        this.id = UUID.randomUUID();
        this.trigger = Objects.requireNonNull(trigger);
        this.productId = productId;
        this.status = NoticeStatus.PENDING_APPROVAL;
        this.summary = truncate(summary, 500);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static MarketingCampaign priceDrop(UUID productId, long oldPrice, long newPrice, String summary, Instant now) {
        MarketingCampaign c = new MarketingCampaign(CampaignTrigger.PRICE_DROP_INTEREST,
                Objects.requireNonNull(productId), summary, now);
        c.oldPrice = oldPrice;
        c.newPrice = newPrice;
        return c;
    }

    /** ABANDONED_CART hoặc ENGAGED_DIGEST (không gắn sản phẩm). */
    public static MarketingCampaign scan(CampaignTrigger trigger, String summary, Instant now) {
        if (trigger == CampaignTrigger.PRICE_DROP_INTEREST) throw new IllegalArgumentException("use priceDrop()");
        return new MarketingCampaign(trigger, null, summary, now);
    }

    /** Lần quét mới: cập nhật mô tả + số đếm (danh sách khách được ghi lại từ đầu). */
    public void refresh(String summary, Long newPrice, int eligible, int suppressed, Instant now) {
        requirePending();
        this.summary = truncate(summary, 500);
        if (newPrice != null) this.newPrice = newPrice;
        this.eligibleCount = eligible;
        this.suppressedCount = suppressed;
        this.updatedAt = now;
    }

    public void markSent(UUID staffId, String message, int sent, int suppressed, Instant now) {
        requirePending();
        this.status = NoticeStatus.SENT;
        this.message = truncate(message, 1000);
        this.sentCount = sent;
        this.suppressedCount = suppressed;
        this.decidedBy = staffId;
        this.decidedAt = now;
        this.updatedAt = now;
    }

    /** staffId = null: hệ thống tự bỏ vì không còn điều kiện (vd giá tăng lại, không còn ai đủ điều kiện). */
    public void dismiss(UUID staffId, String note, Instant now) {
        requirePending();
        this.status = NoticeStatus.DISMISSED;
        this.decidedBy = staffId;
        this.decidedAt = now;
        this.decisionNote = truncate(note, 255);
        this.updatedAt = now;
    }

    public boolean isPending() { return status == NoticeStatus.PENDING_APPROVAL; }

    private void requirePending() {
        if (!isPending()) throw new IllegalStateException("Campaign " + id + " is " + status);
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        String t = s.strip();
        if (t.isEmpty()) return null;
        return t.length() <= max ? t : t.substring(0, max);
    }

    public UUID getId() { return id; }
    public CampaignTrigger getTrigger() { return trigger; }
    public NoticeStatus getStatus() { return status; }
    public UUID getProductId() { return productId; }
    public Long getOldPrice() { return oldPrice; }
    public Long getNewPrice() { return newPrice; }
    public String getSummary() { return summary; }
    public int getEligibleCount() { return eligibleCount; }
    public int getSuppressedCount() { return suppressedCount; }
    public Integer getSentCount() { return sentCount; }
    public String getMessage() { return message; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
