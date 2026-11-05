package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;

public record CompletenessIssue(String kind, Severity severity, String code, List<UUID> productIds,
                                String message, String suggestedAction) {

    public CompletenessIssue {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(code, "code");
        productIds = List.copyOf(productIds);
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(suggestedAction, "suggestedAction");
    }
}
