package com.example.backend.entity;

import jakarta.persistence.*;
import java.io.Serializable;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Persistable;

/** Một khách trong chiến dịch gợi ý: sản phẩm gợi ý, được gửi hay bị chặn và vì sao. */
@Entity
@Table(name = "marketing_campaign_recipients")
@IdClass(CampaignRecipient.Key.class)
public class CampaignRecipient implements Persistable<CampaignRecipient.Key> {
    @Id
    @Column(name = "campaign_id")
    private UUID campaignId;

    @Id
    @Column(name = "customer_id")
    private UUID customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecipientStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "suppress_reason", length = 30)
    private SuppressReason suppressReason;

    @Column(name = "product_ids", nullable = false, length = 1000)
    private String productIds;

    @Column(name = "dedupe_key", length = 200)
    private String dedupeKey;

    @Column(name = "email_id")
    private UUID emailId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Khoá do mình gán: báo cho Spring Data biết dòng mới để persist thẳng, không SELECT trước như merge. */
    @Transient
    private boolean isNew = true;

    protected CampaignRecipient() {}

    @PostLoad
    @PostPersist
    void markNotNew() { this.isNew = false; }

    @Override
    public Key getId() { return new Key(campaignId, customerId); }

    @Override
    public boolean isNew() { return isNew; }

    private CampaignRecipient(UUID campaignId, UUID customerId, List<UUID> products, String dedupeKey,
                              RecipientStatus status, SuppressReason reason, Instant now) {
        this.campaignId = Objects.requireNonNull(campaignId);
        this.customerId = Objects.requireNonNull(customerId);
        this.productIds = products.stream().map(UUID::toString).collect(Collectors.joining(","));
        this.dedupeKey = dedupeKey;
        this.status = status;
        this.suppressReason = reason;
        this.createdAt = now;
    }

    public static CampaignRecipient eligible(UUID campaignId, UUID customerId, List<UUID> products,
                                             String dedupeKey, Instant now) {
        return new CampaignRecipient(campaignId, customerId, products, dedupeKey, RecipientStatus.ELIGIBLE, null, now);
    }

    public static CampaignRecipient suppressed(UUID campaignId, UUID customerId, List<UUID> products,
                                               String dedupeKey, SuppressReason reason, Instant now) {
        return new CampaignRecipient(campaignId, customerId, products, dedupeKey, RecipientStatus.SUPPRESSED,
                Objects.requireNonNull(reason), now);
    }

    /** Lúc bấm gửi, kiểm tra lại: khách có thể vừa hủy đăng ký / vừa mua / vừa nhận email khác. */
    public void suppress(SuppressReason reason) {
        this.status = RecipientStatus.SUPPRESSED;
        this.suppressReason = Objects.requireNonNull(reason);
    }

    public void markSent(UUID emailId, List<UUID> products) {
        this.status = RecipientStatus.SENT;
        this.emailId = emailId;
        this.productIds = products.stream().map(UUID::toString).collect(Collectors.joining(","));
    }

    public List<UUID> productIdList() {
        if (productIds == null || productIds.isBlank()) return List.of();
        return Arrays.stream(productIds.split(",")).map(UUID::fromString).toList();
    }

    public UUID getCampaignId() { return campaignId; }
    public UUID getCustomerId() { return customerId; }
    public RecipientStatus getStatus() { return status; }
    public SuppressReason getSuppressReason() { return suppressReason; }
    public String getDedupeKey() { return dedupeKey; }
    public UUID getEmailId() { return emailId; }
    public Instant getCreatedAt() { return createdAt; }

    public record Key(UUID campaignId, UUID customerId) implements Serializable {
        public Key() { this(null, null); }
    }
}
