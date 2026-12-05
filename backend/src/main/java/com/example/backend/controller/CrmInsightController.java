package com.example.backend.controller;

import com.example.backend.dto.crm.ActivityResponse;
import com.example.backend.dto.crm.TopProductResponse;
import com.example.backend.entity.StaffPermission;
import com.example.backend.service.StaffAccess;
import com.example.backend.service.TrackingService;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** CRM – số liệu tracking cho nhân viên. Role STAFF/OWNER do SecurityConfig chặn; quyền CRM_MARKETING kiểm tra ở đây. */
@RestController
@RequestMapping("/api/v1/admin/crm")
public class CrmInsightController {
    private final StaffAccess access;
    private final TrackingService tracking;

    public CrmInsightController(StaffAccess access, TrackingService tracking) {
        this.access = access;
        this.tracking = tracking;
    }

    /** Tracking tổng thể: sản phẩm được quan tâm nhiều nhất trong `days` ngày (1–365), tối đa `limit` dòng (1–100). */
    @GetMapping("/top-products")
    public List<TopProductResponse> topProducts(@AuthenticationPrincipal UUID staffId,
                                                @RequestParam(defaultValue = "30") int days,
                                                @RequestParam(defaultValue = "20") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return tracking.topProducts(days, limit);
    }

    /** Tracking từng khách: các hành vi gần nhất của một khách (mới nhất trước), tối đa `limit` dòng (1–200). */
    @GetMapping("/customers/{customerId}/activity")
    public List<ActivityResponse> customerActivity(@AuthenticationPrincipal UUID staffId,
                                                   @PathVariable UUID customerId,
                                                   @RequestParam(defaultValue = "50") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return tracking.customerActivity(customerId, limit);
    }
}
