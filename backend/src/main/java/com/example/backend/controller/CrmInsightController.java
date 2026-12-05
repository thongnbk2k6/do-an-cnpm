package com.example.backend.controller;

import com.example.backend.dto.crm.*;
import com.example.backend.entity.LifecycleStage;
import com.example.backend.entity.StaffPermission;
import com.example.backend.service.CampaignService;
import com.example.backend.service.CrmDashboardService;
import com.example.backend.service.CrmProfileService;
import com.example.backend.service.ProductNoticeService;
import com.example.backend.service.StaffAccess;
import com.example.backend.service.TrackingService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** CRM cho nhân viên. Role STAFF/OWNER do SecurityConfig chặn; quyền CRM_MARKETING kiểm tra ở đây. */
@RestController
@RequestMapping("/api/v1/admin/crm")
public class CrmInsightController {
    private final StaffAccess access;
    private final TrackingService tracking;
    private final CrmProfileService profiles;
    private final ProductNoticeService notices;
    private final CampaignService campaigns;
    private final CrmDashboardService dashboard;

    public CrmInsightController(StaffAccess access, TrackingService tracking, CrmProfileService profiles,
                                ProductNoticeService notices, CampaignService campaigns,
                                CrmDashboardService dashboard) {
        this.access = access;
        this.tracking = tracking;
        this.profiles = profiles;
        this.notices = notices;
        this.campaigns = campaigns;
        this.dashboard = dashboard;
    }

    /** Dashboard CRM: chỉ số chính, tracking theo ngày, email, bộ lọc chặn, chuyển đổi sau email, top theo dõi. */
    @GetMapping("/dashboard")
    public CrmDashboardResponse dashboard(@AuthenticationPrincipal UUID staffId,
                                          @RequestParam(defaultValue = "30") int days) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return dashboard.dashboard(days);
    }

    /** Frontend hỏi để ẩn/hiện menu CRM; không ném 403. */
    @GetMapping("/access")
    public CrmAccessResponse access(@AuthenticationPrincipal UUID staffId) {
        return new CrmAccessResponse(access.has(staffId, StaffPermission.CRM_MARKETING), staffId);
    }

    /** Phễu vòng đời khách. */
    @GetMapping("/overview")
    public CrmOverviewResponse overview(@AuthenticationPrincipal UUID staffId) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return profiles.overview(notices.pendingCount(), campaigns.pendingCount());
    }

    /** Tracking tổng thể: sản phẩm được quan tâm nhiều nhất trong `days` ngày (1–365), tối đa `limit` dòng (1–100). */
    @GetMapping("/top-products")
    public List<TopProductResponse> topProducts(@AuthenticationPrincipal UUID staffId,
                                                @RequestParam(defaultValue = "30") int days,
                                                @RequestParam(defaultValue = "20") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return tracking.topProducts(days, limit);
    }

    /**
     * Danh sách khách. stage: lọc giai đoạn; assignee: id nhân viên, "me" = khách tôi phụ trách; q: tìm tên / email.
     */
    @GetMapping("/customers")
    public CrmCustomerPage customers(@AuthenticationPrincipal UUID staffId,
                                     @RequestParam(required = false) LifecycleStage stage,
                                     @RequestParam(required = false) String assignee,
                                     @RequestParam(required = false) String q,
                                     @RequestParam(defaultValue = "0") int page,
                                     @RequestParam(defaultValue = "20") int size) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        UUID assigneeId = assignee == null || assignee.isBlank() ? null
                : "me".equals(assignee) ? staffId : UUID.fromString(assignee);
        return profiles.search(stage, assigneeId, q, page, size);
    }

    /** Hồ sơ 360°: thông tin, giai đoạn, top sở thích, hành vi gần đây. */
    @GetMapping("/customers/{customerId}")
    public CrmCustomerDetail customer(@AuthenticationPrincipal UUID staffId, @PathVariable UUID customerId) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return profiles.detail(customerId, tracking.customerActivity(customerId, 30));
    }

    /** Tracking từng khách: các hành vi gần nhất (mới nhất trước), tối đa `limit` dòng (1–200). */
    @GetMapping("/customers/{customerId}/activity")
    public List<ActivityResponse> customerActivity(@AuthenticationPrincipal UUID staffId,
                                                   @PathVariable UUID customerId,
                                                   @RequestParam(defaultValue = "50") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return tracking.customerActivity(customerId, limit);
    }

    /** Giao khách cho nhân viên phụ trách; staffId = null để bỏ giao. */
    @PatchMapping("/customers/{customerId}/assignee")
    public Map<String, StaffOption> assign(@AuthenticationPrincipal UUID staffId, @PathVariable UUID customerId,
                                           @RequestBody AssignStaffRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        StaffOption assigned = profiles.assign(customerId, request.staffId());
        return java.util.Collections.singletonMap("assignedStaff", assigned);   // Map.of không nhận null
    }

    /** Nhân viên có thể được giao khách. */
    @GetMapping("/staff")
    public List<StaffOption> staff(@AuthenticationPrincipal UUID staffId) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return profiles.staffOptions();
    }

    /** Tính lại giai đoạn của mọi khách ngay (bình thường job chạy lúc 2h sáng). */
    @PostMapping("/profiles/refresh")
    public Map<String, Integer> refresh(@AuthenticationPrincipal UUID staffId) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return Map.of("refreshed", profiles.refreshAll());
    }
}
