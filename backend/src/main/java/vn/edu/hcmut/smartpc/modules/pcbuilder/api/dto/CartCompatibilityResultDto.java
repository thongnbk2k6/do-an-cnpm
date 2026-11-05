package vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto;

import java.util.List;

// Kết quả thẩm định tương thích giỏ hàng trước khi Checkout.
public record CartCompatibilityResultDto(boolean compatible, List<IssueDto> issues) {

    public CartCompatibilityResultDto {
        issues = issues == null ? List.of() : List.copyOf(issues);
    }
}
