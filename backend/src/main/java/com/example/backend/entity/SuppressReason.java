package com.example.backend.entity;

/** Vì sao một khách không được gửi email gợi ý. */
public enum SuppressReason {
    /** Khách chưa đồng ý nhận email marketing (hoặc đã hủy đăng ký). */
    NOT_OPTED_IN,
    /** Đã nhận đủ email gợi ý: tối đa 1 email / 48 giờ và 2 email / tuần. */
    FREQUENCY_CAP,
    /** Mọi sản phẩm gợi ý đều đã mua, hết hàng hoặc ngừng bán. */
    NO_PRODUCTS,
    /** Đã nhận đúng email này rồi (cùng trigger, cùng nội dung). */
    ALREADY_SENT
}
