package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

/**
 * Test case do Admin thêm vào CSDL (plan §4.5, API-59): một snapshot linh kiện và danh sách finding kỳ vọng
 * của rule đang kiểm. Trong một snapshot không được có productId trùng nhau.
 */
public record RuleTestCase(
        UUID id,
        UUID ruleId,
        String name,
        String description,
        BuildSnapshot payload,
        List<ExpectedFinding> expectedFindings,
        Instant createdAt
) {

    public static final int MAX_NAME = 150;
    public static final int MAX_DESCRIPTION = 1000;
    public static final int MAX_COMPONENTS = 16;
    public static final int MAX_EXPECTED = 16;

    public RuleTestCase {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(payload, "payload");
        Objects.requireNonNull(expectedFindings, "expectedFindings");
        Objects.requireNonNull(createdAt, "createdAt");
        expectedFindings = List.copyOf(expectedFindings);
    }

    /** Tạo mới có kiểm tra đầy đủ, gom lỗi thành danh sách issues theo trường. */
    public static RuleTestCase create(UUID id, UUID ruleId, String name, String description, BuildSnapshot payload,
                                      List<ExpectedFinding> expectedFindings, Instant createdAt) {
        List<FieldIssue> issues = new ArrayList<>();
        if (name == null || name.isBlank()) {
            issues.add(new FieldIssue("name", "Tên ca kiểm thử không được để trống."));
        } else if (name.strip().length() > MAX_NAME) {
            issues.add(new FieldIssue("name", "Tên ca kiểm thử không được vượt quá " + MAX_NAME + " ký tự"));
        }

        if (description != null && description.length() > MAX_DESCRIPTION) {
            issues.add(new FieldIssue("description", "Mô tả không được vượt quá " + MAX_DESCRIPTION + " ký tự"));
        }

        if (payload == null) {
            issues.add(new FieldIssue("payload", "Dữ liệu cấu hình kiểm thử không được để trống."));
        } else {
            List<ComponentView> components = payload.components();
            if (components.size() > MAX_COMPONENTS) {
                issues.add(new FieldIssue("payload.components", "Tối đa " + MAX_COMPONENTS + " linh kiện được phép đưa vào kiểm thử"));
            }
            Set<UUID> seenProductIds = new HashSet<>();
            for (ComponentView component : components) {
                if (component.productId() != null && !seenProductIds.add(component.productId())) {
                    issues.add(new FieldIssue("payload.components", "Linh kiện bị trùng mã sản phẩm: " + component.productId()));
                    break;
                }
            }
        }

        if (expectedFindings == null) {
            issues.add(new FieldIssue("expectedFindings", "Danh sách kết quả mong đợi không được để trống."));
        } else if (expectedFindings.size() > MAX_EXPECTED) {
            issues.add(new FieldIssue("expectedFindings", "Tối đa " + MAX_EXPECTED + " kết quả mong đợi được phép khai báo"));
        }

        if (!issues.isEmpty()) {
            throw new DomainException(RuleErrorCode.RULE_TEST_CASE_INVALID, "Ca kiểm thử quy tắc không hợp lệ.",
                    Map.of(), issues);
        }

        String strippedName = name.strip();
        String trimmedDesc = description != null && !description.isBlank() ? description.strip() : null;
        return new RuleTestCase(id, ruleId, strippedName, trimmedDesc, payload, expectedFindings, createdAt);
    }
}
