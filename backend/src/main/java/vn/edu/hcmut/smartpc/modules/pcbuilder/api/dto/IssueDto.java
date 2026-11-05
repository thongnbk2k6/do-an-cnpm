package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

// Vấn đề phát hiện khi thẩm định cấu hình (tương thích, độ đầy đủ hoặc tồn kho).
public record IssueDto(String kind, String severity, String code, List<UUID> productIds,
                       String message, String suggestedAction) {

    public IssueDto {
        Objects.requireNonNull(kind, "kind cannot be null");
        Objects.requireNonNull(severity, "severity cannot be null");
        Objects.requireNonNull(code, "code cannot be null");
        productIds = productIds == null ? List.of() : List.copyOf(productIds);
        message = message == null ? "" : message;
        suggestedAction = suggestedAction == null ? "" : suggestedAction;
    }
}
