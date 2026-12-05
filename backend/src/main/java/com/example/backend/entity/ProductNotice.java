package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Đề xuất thông báo sản phẩm. Hệ thống tạo khi sản phẩm thay đổi đủ điều kiện; KHÔNG tự gửi.
 * Staff có quyền CRM_MARKETING bấm "Gửi cho tất cả" (→ SENT) hoặc "Bỏ qua" (→ DISMISSED).
 * Mỗi sản phẩm + loại chỉ có một đề xuất đang chờ: thay đổi mới được gộp vào (merge*).
 */
@Entity
@Table(name = "product_notices")
public class ProductNotice {
    @Id
    private UUID id;

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private NoticeType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NoticeStatus status;

    @Column(name = "old_price") private Long oldPrice;
    @Column(name = "new_price") private Long newPrice;
    @Column(name = "old_stock") private Integer oldStock;
    @Column(name = "new_stock") private Integer newStock;

    @Column(nullable = false, length = 500)
    private String summary;

    @Column(length = 1000)
    private String message;

    @Column(name = "recipient_count")
    private Integer recipientCount;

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

    protected ProductNotice() {}

    private ProductNotice(UUID productId, NoticeType type, String summary, Instant now) {
        this.id = UUID.randomUUID();
        this.productId = Objects.requireNonNull(productId);
        this.type = Objects.requireNonNull(type);
        this.status = NoticeStatus.PENDING_APPROVAL;
        this.summary = truncate(summary, 500);
        this.createdAt = now;
        this.updatedAt = now;
    }

    public static ProductNotice priceDrop(UUID productId, long oldPrice, long newPrice, String summary, Instant now) {
        ProductNotice n = new ProductNotice(productId, NoticeType.PRICE_DROP, summary, now);
        n.oldPrice = oldPrice;
        n.newPrice = newPrice;
        return n;
    }

    public static ProductNotice restock(UUID productId, int oldStock, int newStock, String summary, Instant now) {
        ProductNotice n = new ProductNotice(productId, NoticeType.RESTOCK, summary, now);
        n.oldStock = oldStock;
        n.newStock = newStock;
        return n;
    }

    public static ProductNotice infoUpdate(UUID productId, String summary, Instant now) {
        return new ProductNotice(productId, NoticeType.INFO_UPDATE, summary, now);
    }

    // ---- gộp thay đổi mới vào đề xuất đang chờ (giữ giá / tồn "cũ" ban đầu) ----
    public void mergePrice(long newPrice, String summary, Instant now) {
        requirePending();
        this.newPrice = newPrice;
        this.summary = truncate(summary, 500);
        this.updatedAt = now;
    }

    public void mergeStock(int newStock, String summary, Instant now) {
        requirePending();
        this.newStock = newStock;
        this.summary = truncate(summary, 500);
        this.updatedAt = now;
    }

    public void mergeInfo(String change, Instant now) {
        requirePending();
        if (!summary.contains(change)) this.summary = truncate(summary + "; " + change, 500);
        this.updatedAt = now;
    }

    // ---- quyết định ----
    public void markSent(UUID staffId, String message, int recipients, Instant now) {
        requirePending();
        this.status = NoticeStatus.SENT;
        this.message = truncate(message, 1000);
        this.recipientCount = recipients;
        this.decidedBy = staffId;
        this.decidedAt = now;
        this.updatedAt = now;
    }

    /** staffId = null: hệ thống tự huỷ vì không còn điều kiện (vd giá tăng lại, hết hàng lại). */
    public void dismiss(UUID staffId, String note, Instant now) {
        requirePending();
        this.status = NoticeStatus.DISMISSED;
        this.decidedBy = staffId;
        this.decidedAt = now;
        this.decisionNote = truncate(note, 255);
        this.updatedAt = now;
    }

    private void requirePending() {
        if (status != NoticeStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Notice " + id + " is " + status + ", not PENDING_APPROVAL");
        }
    }

    private static String truncate(String s, int max) {
        if (s == null) return null;
        String t = s.strip();
        if (t.isEmpty()) return null;
        return t.length() <= max ? t : t.substring(0, max);
    }

    public UUID getId() { return id; }
    public UUID getProductId() { return productId; }
    public NoticeType getType() { return type; }
    public NoticeStatus getStatus() { return status; }
    public Long getOldPrice() { return oldPrice; }
    public Long getNewPrice() { return newPrice; }
    public Integer getOldStock() { return oldStock; }
    public Integer getNewStock() { return newStock; }
    public String getSummary() { return summary; }
    public String getMessage() { return message; }
    public Integer getRecipientCount() { return recipientCount; }
    public UUID getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
