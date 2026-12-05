package com.example.backend.entity;

/** Loại thông báo sản phẩm. Khớp CHECK product_notices_type_chk. */
public enum NoticeType {
    /** Giảm giá ≥ ngưỡng so với giá lúc khách theo dõi. */
    PRICE_DROP,
    /** Hết hàng → có hàng lại. */
    RESTOCK,
    /** Đổi tên / mô tả / thông số. */
    INFO_UPDATE
}
