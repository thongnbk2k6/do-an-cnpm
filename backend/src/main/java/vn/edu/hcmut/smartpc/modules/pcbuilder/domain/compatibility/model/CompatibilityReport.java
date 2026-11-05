package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record CompatibilityReport(
    List<Finding> findings,
    PowerSummary power
) {
    
    public CompatibilityReport {
        Objects.requireNonNull(power, "power");
        findings = List.copyOf(findings);
    }

    public boolean hasBlocking() {
        return findings.stream().anyMatch(finding -> finding.severity().equals(Severity.BLOCKING));
    }

    public boolean hasMissingData() {
        return findings.stream().anyMatch(finding -> finding.kind().equals(FindingKind.MISSING_DATA));
    }

    public boolean hasMissingCriticalData() {
        return findings.stream().anyMatch(finding -> finding.kind().equals(FindingKind.MISSING_CRITICAL_DATA));
    }

    public boolean hasRuleFailure() {
        return findings.stream().anyMatch(finding -> finding.kind().equals(FindingKind.RULE_FAILURE));
    }

    public boolean fullyVerified() {
        return !hasMissingData() && !hasMissingCriticalData() && !hasRuleFailure();
    }

    public List<Finding> findingsFor(UUID productId) {
        return findings.stream().filter(finding -> finding.productIds().contains(productId)).toList();
    }
}
