package com.example.backend.controller;

import com.example.backend.dto.admin.TestEmailRequest;
import com.example.backend.dto.admin.TestEmailResponse;
import com.example.backend.entity.StaffPermission;
import com.example.backend.service.EmailOutboxService;
import com.example.backend.service.StaffAccess;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** CRM – email marketing. Role STAFF/OWNER do SecurityConfig chặn; quyền CRM_MARKETING kiểm tra ở đây. */
@RestController
@RequestMapping("/api/v1/admin/emails")
public class CrmEmailController {
    private final StaffAccess access;
    private final EmailOutboxService emails;

    public CrmEmailController(StaffAccess access, EmailOutboxService emails) {
        this.access = access;
        this.emails = emails;
    }

    /** Gửi email thử để kiểm tra hạ tầng mail. Chỉ xếp hàng; EmailDispatchJob gửi trong ~30 giây. */
    @PostMapping("/test") @ResponseStatus(HttpStatus.ACCEPTED)
    public TestEmailResponse sendTest(@AuthenticationPrincipal UUID staffId,
                                      @Valid @RequestBody TestEmailRequest request) {
        StaffAccess.StaffIdentity staff = access.require(staffId, StaffPermission.CRM_MARKETING);
        UUID id = emails.enqueue(
                null,                                   // không gắn khách hàng
                request.to(),
                "TEST",
                "email/test",
                "[Smart PC] Email thử",
                Map.of("name", staff.fullName()),
                null,                                   // không chống trùng: bấm bao nhiêu gửi bấy nhiêu
                null                                    // gửi ngay ở lượt chạy kế tiếp của job
        ).orElseThrow();                                // dedupeKey null nên luôn có id
        return new TestEmailResponse(id, "PENDING");
    }
}
