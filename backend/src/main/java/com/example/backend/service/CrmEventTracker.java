package com.example.backend.service;

import com.example.backend.entity.CrmEventType;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Ghi event CRM từ các nghiệp vụ có sẵn (thêm giỏ, thêm vào build, theo dõi...) mà không bao giờ ném lỗi.
 * Gọi SAU KHI nghiệp vụ chính đã thành công (từ controller), nên event chỉ có khi hành động thật sự xảy ra.
 * Tách thành bean riêng để lời gọi tracking.recordFromServer đi qua proxy → REQUIRES_NEW có hiệu lực.
 */
@Component
public class CrmEventTracker {
    private static final Logger log = LoggerFactory.getLogger(CrmEventTracker.class);
    private final TrackingService tracking;

    public CrmEventTracker(TrackingService tracking) {
        this.tracking = tracking;
    }

    public void track(String anonymousId, UUID customerId, UUID productId, CrmEventType type) {
        if (anonymousId == null) return;   // khách không đồng ý tracking
        try {
            tracking.recordFromServer(anonymousId, customerId, productId, type);
        } catch (RuntimeException ex) {
            log.warn("Could not record CRM event {} for product {}: {}", type, productId, ex.getMessage());
        }
    }
}
