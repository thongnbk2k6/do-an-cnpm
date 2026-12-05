package com.example.backend.controller;

import com.example.backend.dto.crm.TrackEventRequest;
import com.example.backend.dto.crm.TrackingConfigResponse;
import com.example.backend.service.TrackingService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * CRM tracking cho frontend. config và events mở cho cả khách chưa đăng nhập (xem SecurityConfig).
 * anonymousId đi qua header X-Anonymous-Id; không có header = khách không đồng ý tracking → không ghi.
 */
@RestController
@RequestMapping("/api/v1/tracking")
public class TrackingController {
    public static final String ANONYMOUS_HEADER = "X-Anonymous-Id";

    private final TrackingService tracking;

    public TrackingController(TrackingService tracking) {
        this.tracking = tracking;
    }

    @GetMapping("/config")
    public TrackingConfigResponse config() {
        return new TrackingConfigResponse(tracking.engagedAfter().toSeconds());
    }

    /** Ghi VIEWED / ENGAGED. recorded=false khi bỏ qua (không đồng ý tracking hoặc trùng trong 30 phút). */
    @PostMapping("/events")
    public Map<String, Boolean> track(@RequestHeader(value = ANONYMOUS_HEADER, required = false) String anonymousId,
                                      Authentication authentication,
                                      @Valid @RequestBody TrackEventRequest request) {
        boolean recorded = tracking.recordFromClient(anonymousId, customerIdOf(authentication),
                request.productId(), request.type(), request.dwellSeconds());
        return Map.of("recorded", recorded);
    }

    /** Gọi ngay sau khi đăng nhập: gắn lịch sử ẩn danh của trình duyệt này vào tài khoản. Chỉ CUSTOMER. */
    @PostMapping("/identify")
    public Map<String, Integer> identify(@RequestHeader(value = ANONYMOUS_HEADER, required = false) String anonymousId,
                                         @AuthenticationPrincipal UUID customerId) {
        return Map.of("attached", tracking.identify(anonymousId, customerId));
    }

    /**
     * Chỉ tài khoản CUSTOMER mới gắn customerId. Staff/Owner xem sản phẩm vẫn được tính là lượt xem ẩn danh;
     * nếu gắn id của họ sẽ vi phạm khoá ngoại crm_events.customer_id → customers.
     */
    static UUID customerIdOf(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof UUID id)) return null;
        boolean isCustomer = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_CUSTOMER".equals(a.getAuthority()));
        return isCustomer ? id : null;
    }
}
