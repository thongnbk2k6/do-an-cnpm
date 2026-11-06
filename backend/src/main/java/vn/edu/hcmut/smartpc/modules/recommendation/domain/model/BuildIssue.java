package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record BuildIssue(String kind, String severity, String code, List<UUID> productIds,
                         String message, String suggestedAction) {

    public static final String BLOCKING = "BLOCKING";

    public BuildIssue {
        Objects.requireNonNull(severity, "severity");
        productIds = productIds == null ? List.of() : List.copyOf(productIds);
    }

    public boolean blocking() {
        return BLOCKING.equals(severity);
    }
}
