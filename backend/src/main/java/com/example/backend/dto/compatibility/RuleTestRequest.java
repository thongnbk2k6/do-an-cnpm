package com.example.backend.dto.compatibility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
/**
 * Chạy thử rule trên các test case (UC-04 bước 6). Truyền ruleId để thử rule đã lưu, hoặc rule để thử bản nháp.
 * expected: PASS | WARNING | INFO | UNKNOWN | NOT_APPLICABLE (để trống = chỉ xem kết quả).
 */
public record RuleTestRequest(UUID ruleId, @Valid CompatibilityRuleRequest rule,
                              @NotEmpty @Size(max = 20) List<@Valid Case> cases) {
    public record Case(@NotEmpty @Size(max = 12) List<@NotNull UUID> productIds,
                       @Pattern(regexp = "PASS|WARNING|INFO|UNKNOWN|NOT_APPLICABLE") String expected) {}
}
