package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

public enum FindingKind {
    /** Rule đã cấu hình phát hiện linh kiện không tương thích. */
    RULE_VIOLATION,
    /** Thiếu thông số của rule bắt buộc. */
    MISSING_CRITICAL_DATA,
    /** Thiếu thông số bắt buộc nên rule chưa thể xác nhận tính tương thích. */
    MISSING_DATA,
    /** Rule phát sinh lỗi khi đánh giá; kết quả được xem là chưa xác minh theo hướng fail-closed. */
    RULE_FAILURE
}
