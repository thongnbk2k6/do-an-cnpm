package com.example.backend.controller;

import com.example.backend.dto.crm.NoticeDecisionRequest;
import com.example.backend.dto.crm.ProductNoticeResponse;
import com.example.backend.entity.NoticeStatus;
import com.example.backend.entity.StaffPermission;
import com.example.backend.service.ProductNoticeService;
import com.example.backend.service.StaffAccess;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** CRM – đề xuất thông báo sản phẩm. Hệ thống đề xuất, staff có quyền CRM_MARKETING quyết định gửi. */
@RestController
@RequestMapping("/api/v1/admin/crm/notices")
public class CrmNoticeController {
    private final StaffAccess access;
    private final ProductNoticeService notices;

    public CrmNoticeController(StaffAccess access, ProductNoticeService notices) {
        this.access = access;
        this.notices = notices;
    }

    /** status null = tất cả. */
    @GetMapping
    public List<ProductNoticeResponse> list(@AuthenticationPrincipal UUID staffId,
                                            @RequestParam(required = false) NoticeStatus status,
                                            @RequestParam(defaultValue = "100") int limit) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return notices.list(status, limit);
    }

    /** HTML email sẽ gửi (hiển thị trong iframe trước khi bấm gửi). */
    @PostMapping(value = "/{id}/preview", produces = MediaType.TEXT_HTML_VALUE)
    public String preview(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                          @Valid @RequestBody(required = false) NoticeDecisionRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return notices.preview(id, request == null ? null : request.message());
    }

    /** Gửi email cho toàn bộ người đang theo dõi, một lần. */
    @PostMapping("/{id}/send")
    public ProductNoticeResponse send(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                      @Valid @RequestBody(required = false) NoticeDecisionRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return notices.send(id, staffId, request == null ? null : request.message());
    }

    @PostMapping("/{id}/dismiss")
    public ProductNoticeResponse dismiss(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                         @Valid @RequestBody(required = false) NoticeDecisionRequest request) {
        access.require(staffId, StaffPermission.CRM_MARKETING);
        return notices.dismiss(id, staffId, request == null ? null : request.message());
    }
}
