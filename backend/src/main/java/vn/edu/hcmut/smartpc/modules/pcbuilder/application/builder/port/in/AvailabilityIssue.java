package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in;

import java.util.Objects;
import java.util.UUID;

public record AvailabilityIssue(UUID productId, String reason, String message, String suggestedAction) {

    public AvailabilityIssue {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(suggestedAction, "suggestedAction");
    }
}
