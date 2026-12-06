package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Chiến dịch flash sale: giá sale (FlashSaleItem) và thiết lập giao diện áp dụng trong [startsAt, endsAt).
 * Hết giờ thì mọi nơi tự về giá và giao diện bình thường vì giá được tính lúc có request.
 */
@Entity
@Table(name = "flash_sales")
public class FlashSale {
    @Id private UUID id;
    @Column(nullable = false, length = 120) private String name;
    @Column(name = "starts_at", nullable = false) private Instant startsAt;
    @Column(name = "ends_at", nullable = false) private Instant endsAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private FlashSaleStatus status;
    @Column(name = "badge_text", length = 40) private String badgeText;
    @Column(name = "banner_title", length = 160) private String bannerTitle;
    @Column(name = "banner_subtitle", length = 300) private String bannerSubtitle;
    @Column(name = "banner_image_url", length = 2048) private String bannerImageUrl;
    @Column(name = "theme_color", length = 7) private String themeColor;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by") private Staff createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected FlashSale() {}

    public FlashSale(UUID id, String name, Instant startsAt, Instant endsAt, Staff createdBy, Instant now) {
        this.id = id; this.name = name; this.startsAt = startsAt; this.endsAt = endsAt;
        this.status = FlashSaleStatus.DRAFT; this.createdBy = createdBy;
        this.createdAt = now; this.updatedAt = now;
    }

    /** Đang diễn ra: đã công bố và now nằm trong [startsAt, endsAt). */
    public boolean isLive(Instant now) {
        return status == FlashSaleStatus.PUBLISHED && !now.isBefore(startsAt) && now.isBefore(endsAt);
    }

    public void setSchedule(String name, Instant startsAt, Instant endsAt, Instant now) {
        this.name = name; this.startsAt = startsAt; this.endsAt = endsAt; this.updatedAt = now;
    }

    public void setAppearance(String badgeText, String bannerTitle, String bannerSubtitle,
                              String bannerImageUrl, String themeColor, Instant now) {
        this.badgeText = badgeText; this.bannerTitle = bannerTitle; this.bannerSubtitle = bannerSubtitle;
        this.bannerImageUrl = bannerImageUrl; this.themeColor = themeColor; this.updatedAt = now;
    }

    public void setStatus(FlashSaleStatus status, Instant now) { this.status = status; this.updatedAt = now; }

    /** Kết thúc sớm: đặt giờ kết thúc về hiện tại, giá và giao diện về bình thường ngay. */
    public void endAt(Instant now) { this.endsAt = now; this.updatedAt = now; }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public Instant getStartsAt() { return startsAt; }
    public Instant getEndsAt() { return endsAt; }
    public FlashSaleStatus getStatus() { return status; }
    public String getBadgeText() { return badgeText; }
    public String getBannerTitle() { return bannerTitle; }
    public String getBannerSubtitle() { return bannerSubtitle; }
    public String getBannerImageUrl() { return bannerImageUrl; }
    public String getThemeColor() { return themeColor; }
    public Staff getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
