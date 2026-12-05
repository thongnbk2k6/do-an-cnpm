package com.example.backend.controller;

import com.example.backend.dto.crm.CampaignDetail;
import com.example.backend.dto.crm.CampaignResponse;
import com.example.backend.dto.crm.MarketingEmailRow;
import com.example.backend.dto.crm.NoticeDecisionRequest;
import com.example.backend.entity.NoticeStatus;
import com.example.backend.entity.StaffPermission;
import com.example.backend.service.CampaignService;
import com.example.backend.service.StaffAccess;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** CRM – chiến dịch email gợi ý. Hệ thống gom khách đủ điều kiện, staff có quyền CRM_MARKETING quyết định gửi. */
@RestController
@RequestMapping("/api/v1/admin/crm")
public class CrmCampaignController {
    private final StaffAccess access;
    private final CampaignService campaigns;

    public CrmCampaignController(StaffAccess access, CampaignService campaigns) {
        this.access = access;
        this.campaigns = campaigns;
    }

    /** status null = tất cả. */
    @GetMapping("/campaigns")
    public List<CampaignResponse> list(@AuthenticationPrincipal UUID staffId,
                                       @RequestParam(required = false) NoticeStatus status,
                                       @RequestParam(defaultValue = "100") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.list(status, limit);
    }

    /** Quét ngay (giống job 9h sáng): trả về các chiến dịch đang chờ. */
    @PostMapping("/campaigns/generate")
    public List<CampaignResponse> generate(@AuthenticationPrincipal UUID staffId) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.generate();
    }

    /** Chiến dịch + từng khách: sản phẩm gợi ý, được gửi hay bị chặn (lý do). */
    @GetMapping("/campaigns/{id}")
    public CampaignDetail detail(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.detail(id);
    }

    @PostMapping(value = "/campaigns/{id}/preview", produces = MediaType.TEXT_HTML_VALUE)
    public String preview(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                          @Valid @RequestBody(required = false) NoticeDecisionRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.preview(id, request == null ? null : request.message());
    }

    /** Gửi cho toàn bộ khách đủ điều kiện, một lần (bộ lọc được kiểm tra lại lúc bấm). */
    @PostMapping("/campaigns/{id}/send")
    public CampaignResponse send(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                 @Valid @RequestBody(required = false) NoticeDecisionRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.send(id, staffId, request == null ? null : request.message());
    }

    @PostMapping("/campaigns/{id}/dismiss")
    public CampaignResponse dismiss(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                    @Valid @RequestBody(required = false) NoticeDecisionRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.dismiss(id, staffId, request == null ? null : request.message());
    }

    /** Hồ sơ 360°: email gợi ý + thông báo sản phẩm khách đã nhận. */
    @GetMapping("/customers/{customerId}/emails")
    public List<MarketingEmailRow> customerEmails(@AuthenticationPrincipal UUID staffId,
                                                  @PathVariable UUID customerId,
                                                  @RequestParam(defaultValue = "20") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return campaigns.customerEmails(customerId, limit);
    }
}
