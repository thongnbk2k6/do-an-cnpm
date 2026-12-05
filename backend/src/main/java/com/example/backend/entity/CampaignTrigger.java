package com.example.backend.entity;

/** Lý do hệ thống tạo chiến dịch email gợi ý (giai đoạn 5). */
public enum CampaignTrigger {
    /** Sản phẩm khách quan tâm (điểm ≥ ngưỡng, chưa theo dõi) vừa giảm giá ≥ ngưỡng %. */
    PRICE_DROP_INTEREST,
    /** Giỏ hàng không thay đổi quá N giờ mà chưa đặt hàng. */
    ABANDONED_CART,
    /** Lead nóng (ENGAGED) chưa mua gì: gửi top sản phẩm quan tâm nhất. */
    ENGAGED_DIGEST
}
