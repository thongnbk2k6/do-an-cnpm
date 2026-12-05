package com.example.backend.service;

import com.example.backend.entity.CampaignTrigger;
import com.example.backend.entity.CrmProfile;
import com.example.backend.entity.Product;
import com.example.backend.entity.SuppressReason;
import com.example.backend.repository.CrmProfileRepository;
import com.example.backend.repository.MarketingQueryRepository;
import com.example.backend.repository.ProductRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Bộ lọc chặn email gợi ý. Mỗi ứng viên đi qua lần lượt:
 *   1. Chưa opt-in                         → NOT_OPTED_IN
 *   2. Đã nhận đúng email này (dedupe key) → ALREADY_SENT
 *   3. Bỏ sản phẩm đã mua / hết hàng / ngừng bán; không còn gì → NO_PRODUCTS
 *      (giỏ hàng bỏ quên không lọc "đã mua": khách tự cho lại vào giỏ nghĩa là muốn mua thêm)
 *   4. Vượt giới hạn tần suất               → FREQUENCY_CAP
 *      (mặc định 1 email / 48 giờ, 2 email / 7 ngày; email tổng hợp lead nóng: 0 email gợi ý nào trong 7 ngày)
 * Thông báo sản phẩm theo dõi (GĐ4) không tính vào giới hạn: đó là thứ khách tự yêu cầu.
 * Không tự mở transaction: chạy trong transaction của CampaignService.
 */
@Component
public class RecommendationEngine {
    public static final String EMAIL_KIND = "RECOMMENDATION";

    private final MarketingQueryRepository queries;
    private final CrmProfileRepository profiles;
    private final ProductRepository products;
    private final Duration shortWindow;
    private final int shortMax;
    private final Duration longWindow;
    private final int longMax;

    public RecommendationEngine(MarketingQueryRepository queries, CrmProfileRepository profiles,
                                ProductRepository products,
                                @Value("${app.marketing.cap-short-window:PT48H}") Duration shortWindow,
                                @Value("${app.marketing.cap-short-max:1}") int shortMax,
                                @Value("${app.marketing.cap-long-window:P7D}") Duration longWindow,
                                @Value("${app.marketing.cap-long-max:2}") int longMax) {
        this.queries = queries;
        this.profiles = profiles;
        this.products = products;
        this.shortWindow = shortWindow;
        this.shortMax = shortMax;
        this.longWindow = longWindow;
        this.longMax = longMax;
    }

    /** Ứng viên: khách + sản phẩm muốn gợi ý (theo thứ tự ưu tiên) + khoá chống trùng của email. */
    public record Candidate(UUID customerId, List<UUID> productIds, String dedupeKey) {}

    /** Kết quả: reason null = đủ điều kiện; products = sản phẩm còn lại sau khi lọc (tối đa maxProducts). */
    public record Verdict(Candidate candidate, List<Product> products, SuppressReason reason) {
        public boolean eligible() { return reason == null; }
    }

    public List<Verdict> evaluate(CampaignTrigger trigger, List<Candidate> candidates, int maxProducts, Instant now) {
        if (candidates.isEmpty()) return List.of();
        Set<UUID> customerIds = candidates.stream().map(Candidate::customerId).collect(Collectors.toSet());
        Set<UUID> productIds = candidates.stream().flatMap(c -> c.productIds().stream()).collect(Collectors.toSet());
        Set<String> keys = candidates.stream().map(Candidate::dedupeKey).filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // Mỗi loại dữ liệu một câu truy vấn cho cả lô (tránh N+1).
        Map<UUID, Boolean> optIn = profiles.findAllById(customerIds).stream()
                .collect(Collectors.toMap(CrmProfile::getCustomerId, CrmProfile::isMarketingOptIn));
        Set<String> sentKeys = keys.isEmpty() ? Set.of() : new HashSet<>(queries.existingDedupeKeys(keys));
        Map<UUID, Product> productById = products.findAllById(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        boolean skipBought = trigger == CampaignTrigger.ABANDONED_CART;
        Set<String> bought = productIds.isEmpty() || skipBought ? Set.of() : queries.purchased(customerIds, productIds).stream()
                .map(p -> p.getCustomerId() + ":" + p.getProductId()).collect(Collectors.toSet());
        Map<UUID, MarketingQueryRepository.RecentEmails> recent = queries.recentEmails(EMAIL_KIND, customerIds,
                        now.minus(shortWindow), now.minus(longWindow)).stream()
                .collect(Collectors.toMap(MarketingQueryRepository.RecentEmails::getCustomerId, Function.identity()));

        List<Verdict> out = new ArrayList<>(candidates.size());
        for (Candidate c : candidates) {
            List<Product> usable = c.productIds().stream()
                    .map(productById::get)
                    .filter(p -> p != null && p.isActive() && p.getQuantity() > 0)
                    .filter(p -> !bought.contains(c.customerId() + ":" + p.getId()))
                    .limit(maxProducts)
                    .toList();
            out.add(new Verdict(c, usable, reasonFor(trigger, c, usable, optIn, sentKeys, recent.get(c.customerId()))));
        }
        return out;
    }

    private SuppressReason reasonFor(CampaignTrigger trigger, Candidate c, List<Product> usable,
                                     Map<UUID, Boolean> optIn, Set<String> sentKeys,
                                     MarketingQueryRepository.RecentEmails recent) {
        if (!optIn.getOrDefault(c.customerId(), false)) return SuppressReason.NOT_OPTED_IN;
        if (c.dedupeKey() != null && sentKeys.contains(c.dedupeKey())) return SuppressReason.ALREADY_SENT;
        if (usable.isEmpty()) return SuppressReason.NO_PRODUCTS;
        long inShort = recent == null ? 0 : recent.getShortCount();
        long inLong = recent == null ? 0 : recent.getLongCount();
        // Email tổng hợp là loại "không gấp": chỉ gửi khi cả tuần chưa nhận email gợi ý nào.
        int longLimit = trigger == CampaignTrigger.ENGAGED_DIGEST ? 1 : longMax;
        if (inShort >= shortMax || inLong >= longLimit) return SuppressReason.FREQUENCY_CAP;
        return null;
    }
}
