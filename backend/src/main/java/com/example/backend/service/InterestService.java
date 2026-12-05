package com.example.backend.service;

import com.example.backend.entity.CrmEventType;
import com.example.backend.repository.CustomerProductInterestRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Điểm quan tâm của khách với từng sản phẩm (customer_product_interest).
 * Cộng ngay khi có event; giảm ×decayFactor mỗi đêm nên bảng xếp hạng phản ánh sở thích GẦN ĐÂY.
 */
@Service
public class InterestService {
    private final CustomerProductInterestRepository interests;
    private final BigDecimal decayFactor;
    private final BigDecimal minScore;

    public InterestService(CustomerProductInterestRepository interests,
                           @Value("${app.crm.decay-factor:0.9}") BigDecimal decayFactor,
                           @Value("${app.crm.min-score:0.5}") BigDecimal minScore) {
        this.interests = interests;
        this.decayFactor = decayFactor;
        this.minScore = minScore;
    }

    /** Event của khách đã đăng nhập: cộng điểm theo loại event. Chạy trong transaction của nơi gọi. */
    @Transactional
    public void addPoints(UUID customerId, UUID productId, CrmEventType type, Instant at) {
        interests.addPoints(customerId, productId, BigDecimal.valueOf(type.score()), at);
    }

    /** Khách vừa đăng nhập: cộng điểm các event ẩn danh của trình duyệt (gọi TRƯỚC khi gắn customer_id). */
    @Transactional
    public int addFromAnonymous(String anonymousId, UUID customerId) {
        return interests.addFromAnonymous(anonymousId, customerId, decayFactor.doubleValue());
    }

    /** Job đêm: giảm điểm toàn bộ rồi bỏ các dòng quá nhỏ. Trả về số dòng bị xoá. */
    @Transactional
    public int decayAll() {
        interests.decayAll(decayFactor);
        return interests.deleteBelow(minScore);
    }
}
