package com.example.backend.dto.crm;

import java.util.List;
import java.util.UUID;

/** Dashboard CRM: 6 khối, cùng một khoảng thời gian (days ngày gần nhất). */
public record CrmDashboardResponse(
        int days,
        int conversionWindowDays,
        Kpis kpis,
        List<DailyEvents> daily,
        List<EmailKind> emails,
        List<Suppression> suppression,
        List<Conversion> conversion,
        List<WatchedProduct> topWatched) {

    /** ① Chỉ số chính. optInRate: 0..1. */
    public record Kpis(long totalCustomers, long optedIn, double optInRate, long activeWatchers, long activeWatches,
                       long emailsSent) {}

    /** ② Tracking một ngày (yyyy-MM-dd, giờ Việt Nam). */
    public record DailyEvents(String day, long views, long engaged, long addToCart, long addToBuild, long watches) {}

    /** ③ Email theo loại: RECOMMENDATION | PRODUCT_NOTICE. */
    public record EmailKind(String kind, long pending, long sent, long failed, long suppressed) {}

    /** ④ Lý do chặn: NOT_OPTED_IN | FREQUENCY_CAP | NO_PRODUCTS | ALREADY_SENT. */
    public record Suppression(String reason, long total) {}

    /** ⑤ Chuyển đổi sau email (đếm theo email). */
    public record Conversion(String kind, long emails, long visited, long addedToCart, long ordered) {}

    /** ⑥ Sản phẩm được theo dõi nhiều. maxWatchedPrice: giá cao nhất lúc khách bắt đầu theo dõi. */
    public record WatchedProduct(UUID productId, String name, String imageUrl, long price, int stock, long watchers,
                                 long maxWatchedPrice) {}
}
