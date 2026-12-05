package com.example.backend.entity;

import java.util.Set;

/** Các giá trị hợp lệ cho Staff.permissions. */
public final class StaffPermission {
    public static final String PRODUCT_MANAGE = "PRODUCT_MANAGE";
    public static final String INVENTORY_MANAGE = "INVENTORY_MANAGE";
    public static final String ORDER_MANAGE = "ORDER_MANAGE";
    public static final String REPORT_VIEW = "REPORT_VIEW";
    public static final String STAFF_MANAGE = "STAFF_MANAGE";
    /** CRM: xem dữ liệu quan tâm của khách, duyệt và gửi thông báo / email marketing. */
    public static final String CRM_MARKETING = "CRM_MARKETING";

    /** Quyền mặc định khi tạo nhân viên mới. */
    public static final Set<String> DEFAULT_STAFF = Set.of(PRODUCT_MANAGE, INVENTORY_MANAGE, ORDER_MANAGE);

    private StaffPermission() {}
}
