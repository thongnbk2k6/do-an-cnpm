package com.example.backend.entity;

/**
 * Giai đoạn vòng đời của khách trong CRM. "Lead" không phải bảng riêng mà là giai đoạn LEAD / ENGAGED.
 * Giá trị phải khớp CHECK crm_profiles_stage_chk trong 015_crm_interest_profiles.sql.
 */
public enum LifecycleStage {
    /** Có tài khoản, chưa mua đơn nào. */
    LEAD,
    /** Chưa mua, nhưng tổng điểm quan tâm cao: lead nóng. */
    ENGAGED,
    /** Đã mua 1 đơn. */
    CUSTOMER,
    /** Đã mua từ 2 đơn. */
    REPEAT,
    /** Đã từng mua nhưng lâu không hoạt động. */
    AT_RISK
}
