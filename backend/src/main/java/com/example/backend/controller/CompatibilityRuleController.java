package com.example.backend.controller;

import com.example.backend.dto.compatibility.CompatibilityRuleRequest;
import com.example.backend.dto.compatibility.CompatibilityRuleResponse;
import com.example.backend.dto.compatibility.RuleStatusRequest;
import com.example.backend.dto.compatibility.RuleTestRequest;
import com.example.backend.dto.compatibility.RuleTestResponse;
import com.example.backend.dto.compatibility.SpecOption;
import com.example.backend.service.CompatibilityRuleService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Quản lý rule tương thích (FR-30). Quyền STAFF/OWNER theo /admin/** trong SecurityConfig. Rule không xoá, chỉ tắt. */
@RestController
@RequestMapping("/api/v1/admin/compatibility-rules")
public class CompatibilityRuleController {
    private final CompatibilityRuleService service;

    public CompatibilityRuleController(CompatibilityRuleService service) {
        this.service = service;
    }

    @GetMapping
    public List<CompatibilityRuleResponse> list() {
        return service.list();
    }

    /** Danh mục và thông số kỹ thuật dùng được trong rule (dropdown của form). */
    @GetMapping("/spec-options")
    public List<SpecOption> specOptions() {
        return service.specOptions();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CompatibilityRuleResponse create(@AuthenticationPrincipal UUID staffId,
                                            @Valid @RequestBody CompatibilityRuleRequest request) {
        return service.create(staffId, request);
    }

    @PutMapping("/{id}")
    public CompatibilityRuleResponse update(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                            @Valid @RequestBody CompatibilityRuleRequest request) {
        return service.update(staffId, id, request);
    }

    @PatchMapping("/{id}/status")
    public CompatibilityRuleResponse setStatus(@AuthenticationPrincipal UUID staffId, @PathVariable UUID id,
                                               @Valid @RequestBody RuleStatusRequest request) {
        return service.setActive(staffId, id, request.active());
    }

    /** Chạy thử rule trên test case (UC-04 bước 6); không lưu gì. */
    @PostMapping("/tests")
    public RuleTestResponse test(@Valid @RequestBody RuleTestRequest request) {
        return service.test(request);
    }
}
