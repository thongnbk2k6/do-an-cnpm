package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Thông tin cấu hình bất biến đã được chấp nhận để xử lý giỏ hàng. */
public record ValidatedBuildDto(UUID buildId, boolean valid, List<BuildItemDto> items) {

    public ValidatedBuildDto {
        Objects.requireNonNull(buildId, "buildId");
        items = List.copyOf(Objects.requireNonNull(items, "items"));
    }
}
