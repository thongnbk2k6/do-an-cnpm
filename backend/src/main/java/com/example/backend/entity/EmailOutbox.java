package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Một email trong hàng đợi. Nơi khác chỉ tạo bản ghi (enqueue); EmailDispatchJob gửi.
 * Vòng đời: PENDING → SENT
 *              ↓ lỗi (attempts < max) → PENDING, lùi scheduledAt
 *              ↓ lỗi lần cuối         → FAILED
 *              ↓ bị bộ lọc chặn       → SUPPRESSED
 */
@Entity
@Table(name = "email_outbox")
public class EmailOutbox {
    @Id
    private UUID id;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "to_email", nullable = false, length = 255)
    private String toEmail;

    @Column(nullable = false, length = 50)
    private String kind;

    @Column(nullable = false, length = 80)
    private String template;

    @Column(nullable = false, length = 255)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Column(name = "dedupe_key", length = 200)
    private String dedupeKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EmailStatus status;

    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected EmailOutbox() {}

    public EmailOutbox(UUID customerId, String toEmail, String kind, String template, String subject,
                       String payload, String dedupeKey, Instant scheduledAt, Instant now) {
        this.id = UUID.randomUUID();
        this.customerId = customerId;
        this.toEmail = Objects.requireNonNull(toEmail, "toEmail");
        this.kind = Objects.requireNonNull(kind, "kind");
        this.template = Objects.requireNonNull(template, "template");
        this.subject = Objects.requireNonNull(subject, "subject");
        this.payload = payload == null ? "{}" : payload;
        this.dedupeKey = dedupeKey;
        this.status = EmailStatus.PENDING;
        this.createdAt = Objects.requireNonNull(now, "createdAt");
        this.scheduledAt = scheduledAt == null ? now : scheduledAt;
    }

    public void markSent(Instant now) {
        require(status == EmailStatus.PENDING, "Only a pending email can be sent");
        status = EmailStatus.SENT;
        sentAt = Objects.requireNonNull(now, "sentAt");
        lastError = null;
    }

    /** Gửi lỗi: còn lượt thì hẹn thử lại sau (5 phút × số lần đã thử), hết lượt thì FAILED. */
    public void markAttemptFailed(String error, int maxAttempts, Instant now) {
        require(status == EmailStatus.PENDING, "Only a pending email can fail");
        attempts++;
        lastError = truncate(error);
        if (attempts >= maxAttempts) {
            status = EmailStatus.FAILED;
        } else {
            scheduledAt = now.plus(Duration.ofMinutes(5L * attempts));
        }
    }

    /** Bộ lọc chặn không gửi (giai đoạn 5). reason vd: FREQUENCY_CAP, NOT_OPTED_IN. */
    public void markSuppressed(String reason){
        require(status == EmailStatus.PENDING, "Only a pending email can be suppressed");
        status = EmailStatus.SUPPRESSED;
        lastError = truncate(reason);
    }

    private static String truncate(String text) {
        if (text == null) return null;
        return text.length() <= 500 ? text : text.substring(0, 500);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public String getToEmail() { return toEmail; }
    public String getKind() { return kind; }
    public String getTemplate() { return template; }
    public String getSubject() { return subject; }
    public String getPayload() { return payload; }
    public String getDedupeKey() { return dedupeKey; }
    public EmailStatus getStatus() { return status; }
    public Instant getScheduledAt() { return scheduledAt; }
    public int getAttempts() { return attempts; }
    public String getLastError() { return lastError; }
    public Instant getSentAt() { return sentAt; }
    public Instant getCreatedAt() { return createdAt; }
}