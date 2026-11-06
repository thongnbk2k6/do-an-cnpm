package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

/**
 * Một finding kỳ vọng trong test case. Chỉ so kind và severity, không so message,
 * nhờ vậy thay đổi văn bản hiển thị không làm hỏng test case.
 */
public record ExpectedFinding(FindingKind kind, Severity severity) {

    public ExpectedFinding {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(severity, "severity");
    }
}
