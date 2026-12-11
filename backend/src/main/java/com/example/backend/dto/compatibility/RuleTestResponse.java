package com.example.backend.dto.compatibility;
import java.util.List;
/** passed = null khi case không ghi kết quả mong đợi. */
public record RuleTestResponse(boolean allPassed, List<CaseResult> cases) {
    public record CaseResult(int index, String status, String message, String expected, Boolean passed) {}
}
