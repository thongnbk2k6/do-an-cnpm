package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record Finding(
    FindingKind kind,
    Severity severity,
    String ruleCode,
    List<UUID> productIds,
    String message,
    String suggestedAction
) {

    public Finding {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(ruleCode, "ruleCode");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(suggestedAction, "suggestedAction");
        productIds = List.copyOf(productIds);
    }
}
