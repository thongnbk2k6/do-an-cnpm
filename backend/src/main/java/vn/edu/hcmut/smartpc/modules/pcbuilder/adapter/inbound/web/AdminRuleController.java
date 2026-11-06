package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleRequests.ParametersRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleRequests.StatusRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleRequests.TestCaseRequest;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.RuleDetailResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.RuleResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.TestCaseResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.dto.RuleResponses.TestRunResponse;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web.mapper.RuleWebMapper;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.ManageRuleUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.RunRuleTestUseCase;
import vn.edu.hcmut.smartpc.shared.security.CurrentUser;

/**
 * Quản trị rule tương thích (Phase 6, API-56..62). Toàn bộ endpoint yêu cầu STAFF hoặc OWNER (plan C1).
 * Controller chỉ gọi port.in (R3). Lỗi nghiệp vụ được BuilderExceptionHandler chuyển sang ApiError.
 */
@RestController
@RequestMapping("/api/v1/admin/compatibility-rules")
@PreAuthorize("hasAnyRole('STAFF', 'OWNER')")
public class AdminRuleController {

    private final ManageRuleUseCase manage;
    private final RunRuleTestUseCase testRuns;

    public AdminRuleController(ManageRuleUseCase manage, RunRuleTestUseCase testRuns) {
        this.manage = Objects.requireNonNull(manage, "manage");
        this.testRuns = Objects.requireNonNull(testRuns, "testRuns");
    }

    /** API-56: Danh sách toàn bộ rule quản trị. */
    @GetMapping
    public List<RuleResponse> list() {
        return manage.listRules().stream().map(RuleWebMapper::toRuleResponse).toList();
    }

    /** API-57: Chi tiết một rule quản trị và các test case liên quan. */
    @GetMapping("/{ruleId}")
    public RuleDetailResponse get(@PathVariable("ruleId") UUID ruleId) {
        return RuleWebMapper.toDetailResponse(manage.getRule(ruleId));
    }

    /** API-58: Sửa tham số cấu hình rule. Nếu rule đang bật, bộ kiểm thử phải PASS 100% trước khi lưu (UC-04 A2). */
    @PatchMapping("/{ruleId}/parameters")
    public RuleResponse updateParameters(@AuthenticationPrincipal Jwt jwt,
                                         @PathVariable("ruleId") UUID ruleId,
                                         @Valid @RequestBody ParametersRequest request) {
        return updateParameters(actorId(jwt), ruleId, request);
    }

    /** API-59: Thêm test case vào CSDL. */
    @PostMapping("/{ruleId}/test-cases")
    public ResponseEntity<TestCaseResponse> addTestCase(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable("ruleId") UUID ruleId,
                                                        @Valid @RequestBody TestCaseRequest request) {
        return addTestCase(actorId(jwt), ruleId, request);
    }

    /** API-60: Xóa test case khỏi CSDL. */
    @DeleteMapping("/{ruleId}/test-cases/{testCaseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTestCase(@AuthenticationPrincipal Jwt jwt,
                               @PathVariable("ruleId") UUID ruleId,
                               @PathVariable("testCaseId") UUID testCaseId) {
        deleteTestCase(actorId(jwt), ruleId, testCaseId);
    }

    /** API-61: Chạy bộ kiểm thử rule (chạy cả test case CSDL và golden cases). Luôn trả 200 kèm báo cáo. */
    @PostMapping("/{ruleId}/test-runs")
    public TestRunResponse runTests(@PathVariable("ruleId") UUID ruleId) {
        return RuleWebMapper.toTestRunResponse(testRuns.run(ruleId));
    }

    /** API-62: Bật/tắt rule. Bật phải qua cổng kiểm thử, tắt rule bắt buộc bị từ chối. */
    @PatchMapping("/{ruleId}/status")
    public RuleResponse changeStatus(@AuthenticationPrincipal Jwt jwt,
                                     @PathVariable("ruleId") UUID ruleId,
                                     @Valid @RequestBody StatusRequest request) {
        return changeStatus(actorId(jwt), ruleId, request);
    }

    // Các method hỗ trợ gọi trực tiếp khi test hoặc ủy thác
    RuleResponse updateParameters(UUID actorId, UUID ruleId, ParametersRequest request) {
        return RuleWebMapper.toRuleResponse(manage.updateParameters(actorId, ruleId, request.parameters()));
    }

    ResponseEntity<TestCaseResponse> addTestCase(UUID actorId, UUID ruleId, TestCaseRequest request) {
        TestCaseResponse body = RuleWebMapper.toTestCaseResponse(
                manage.addTestCase(actorId, ruleId, RuleWebMapper.toNewTestCase(request)));
        return ResponseEntity.created(URI.create(
                "/api/v1/admin/compatibility-rules/" + ruleId + "/test-cases/" + body.id())).body(body);
    }

    void deleteTestCase(UUID actorId, UUID ruleId, UUID testCaseId) {
        manage.deleteTestCase(actorId, ruleId, testCaseId);
    }

    RuleResponse changeStatus(UUID actorId, UUID ruleId, StatusRequest request) {
        return RuleWebMapper.toRuleResponse(manage.changeStatus(actorId, ruleId, request.active()));
    }

    private static UUID actorId(Jwt jwt) {
        return CurrentUser.from(Objects.requireNonNull(jwt, "authenticated JWT")).id();
    }
}
