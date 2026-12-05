package com.example.backend.service;

import com.example.backend.dto.crm.ActivityResponse;
import com.example.backend.dto.crm.TopProductResponse;
import com.example.backend.entity.CrmEvent;
import com.example.backend.entity.CrmEventType;
import com.example.backend.entity.Product;
import com.example.backend.repository.CrmEventRepository;
import com.example.backend.repository.CrmEventRepository.ProductInterestStat;
import com.example.backend.repository.ProductRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * CRM tracking: ghi hành vi của khách với sản phẩm, gộp lịch sử ẩn danh khi đăng nhập, đọc thống kê.
 * Không có anonymousId = khách không đồng ý tracking → không ghi gì.
 */
@Service
public class TrackingService {
    /** UUID do frontend tạo; chấp nhận chữ, số, gạch ngang để không phụ thuộc định dạng chính xác. */
    private static final Pattern ANONYMOUS_ID = Pattern.compile("[A-Za-z0-9-]{8,64}");
    /** Chỉ hai loại này được frontend gửi lên; các loại còn lại do backend tự ghi. */
    private static final Set<CrmEventType> CLIENT_TYPES = Set.of(CrmEventType.VIEWED, CrmEventType.ENGAGED);

    private final CrmEventRepository events;
    private final ProductRepository products;
    private final Duration dedupeWindow;
    private final Duration engagedAfter;
    private final InterestService interests;
    private final CrmProfileService profiles;

    public TrackingService(CrmEventRepository events, ProductRepository products,
                           InterestService interests, CrmProfileService profiles,
                           @Value("${app.tracking.dedupe-window:PT30M}") Duration dedupeWindow,
                           @Value("${app.tracking.engaged-after:PT45S}") Duration engagedAfter) {
        this.events = events;
        this.products = products;
        this.interests = interests;
        this.profiles = profiles;
        this.dedupeWindow = dedupeWindow;
        this.engagedAfter = engagedAfter;
    }

    /** Ngưỡng thời gian xem thực; controller trả cho frontend để đồng hồ popup dùng chung một con số. */
    public Duration engagedAfter() { return engagedAfter; }

    // ---------------------------------------------------------------- ghi event

    /** Event từ frontend (POST /tracking/events): chỉ VIEWED / ENGAGED. */
    @Transactional
    public boolean recordFromClient(String anonymousId, UUID customerId, UUID productId,
                                    CrmEventType type, Integer dwellSeconds) {
        if (!CLIENT_TYPES.contains(type)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Loại event không được gửi từ client: " + type);
        }
        if (type == CrmEventType.ENGAGED && (dwellSeconds == null || dwellSeconds < engagedAfter.toSeconds())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "ENGAGED cần dwellSeconds >= " + engagedAfter.toSeconds());
        }
        if (!products.existsById(productId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm");
        }
        return save(anonymousId, customerId, productId, type, dwellSeconds);
    }

    /**
     * Event do backend ghi trong nghiệp vụ có sẵn (ADD_TO_CART, ADD_TO_BUILD, WATCH).
     * REQUIRES_NEW: chạy transaction riêng, nên lỗi tracking không làm rollback nghiệp vụ chính.
     * Nơi gọi vẫn phải bọc try/catch (xem CartService.add).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean recordFromServer(String anonymousId, UUID customerId, UUID productId, CrmEventType type) {
        return save(anonymousId, customerId, productId, type, null);
    }

    /** Trả về true nếu đã lưu, false nếu bỏ qua (không đồng ý tracking hoặc trùng). */
    private boolean save(String anonymousId, UUID customerId, UUID productId,
                         CrmEventType type, Integer dwellSeconds) {
        if (!isValidAnonymousId(anonymousId)) return false;
        Instant now = Instant.now();
        // Mọi loại event: một khách + một sản phẩm + một loại chỉ tính 1 lần trong cửa sổ chống trùng
        // (F5, mở lại tab, bấm thêm giỏ nhiều lần, đổi số lượng trong build...).
        if (events.existsByAnonymousIdAndProductIdAndEventTypeAndOccurredAtAfter(
                anonymousId, productId, type, now.minus(dedupeWindow))) {
            return false;
        }
        events.save(new CrmEvent(anonymousId, customerId, productId, type, dwellSeconds, now));
        if (customerId != null) {
            // Khách đã đăng nhập: cộng điểm quan tâm + cập nhật hồ sơ CRM (có thể LEAD → ENGAGED ngay).
            interests.addPoints(customerId, productId, type, now);
            profiles.onActivity(customerId);
        }
        return true;
    }

    // ---------------------------------------------------------------- gộp lịch sử

    /**
     * Gọi sau khi khách đăng nhập: cộng điểm các event ẩn danh của trình duyệt này,
     * gắn chúng vào tài khoản, rồi cập nhật hồ sơ CRM. Thứ tự quan trọng: cộng điểm TRƯỚC khi gắn.
     */
    @Transactional
    public int identify(String anonymousId, UUID customerId) {
        if (!isValidAnonymousId(anonymousId) || customerId == null) return 0;
        interests.addFromAnonymous(anonymousId, customerId);
        int attached = events.attachToCustomer(anonymousId, customerId);
        if (attached > 0) profiles.onActivity(customerId);
        return attached;
    }

    // ---------------------------------------------------------------- thống kê (màn hình CRM)

    /** Tracking tổng thể: top sản phẩm được quan tâm trong `days` ngày gần nhất. */
    @Transactional(readOnly = true)
    public List<TopProductResponse> topProducts(int days, int limit) {
        int safeDays = Math.clamp(days, 1, 365);
        int safeLimit = Math.clamp(limit, 1, 100);
        List<ProductInterestStat> stats = events.topProducts(
                Instant.now().minus(Duration.ofDays(safeDays)), PageRequest.of(0, safeLimit));
        Map<UUID, Product> byId = loadProducts(stats.stream().map(ProductInterestStat::getProductId).toList());

        List<TopProductResponse> result = new ArrayList<>();
        int rank = 1;
        for (ProductInterestStat s : stats) {
            Product p = byId.get(s.getProductId());
            if (p == null) continue;   // sản phẩm vừa bị xoá giữa hai truy vấn
            result.add(new TopProductResponse(rank++, p.getId(), p.getName(), p.getBrand(), p.getImageUrl(),
                    p.getPrice(), p.getQuantity(), s.getVisitors(), s.getViews(), s.getEngaged(),
                    s.getAddToCart(), s.getAddToBuild(), s.getWatches(), s.getScore()));
        }
        return result;
    }

    /** Tracking từng khách: các hành vi gần nhất của một khách. */
    @Transactional(readOnly = true)
    public List<ActivityResponse> customerActivity(UUID customerId, int limit) {
        List<CrmEvent> recent = events.findByCustomerIdOrderByOccurredAtDesc(
                customerId, PageRequest.of(0, Math.clamp(limit, 1, 200)));
        Map<UUID, Product> byId = loadProducts(recent.stream().map(CrmEvent::getProductId).distinct().toList());
        return recent.stream()
                .map(e -> new ActivityResponse(e.getProductId(),
                        byId.containsKey(e.getProductId()) ? byId.get(e.getProductId()).getName() : null,
                        e.getEventType(), e.getDwellSeconds(), e.getOccurredAt()))
                .toList();
    }

    // ---------------------------------------------------------------- helper

    /** Một truy vấn cho cả danh sách, tránh N+1. */
    private Map<UUID, Product> loadProducts(List<UUID> ids) {
        if (ids.isEmpty()) return Map.of();
        return products.findAllById(ids).stream().collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    private static boolean isValidAnonymousId(String anonymousId) {
        return anonymousId != null && ANONYMOUS_ID.matcher(anonymousId).matches();
    }
}
