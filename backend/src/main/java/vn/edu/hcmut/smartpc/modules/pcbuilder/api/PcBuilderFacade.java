package vn.edu.hcmut.smartpc.modules.pcbuilder.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildDemandDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildLineItemDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.CartCompatibilityResultDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.ValidatedBuildDto;

// Bề mặt công khai của module pcbuilder cho các module khác trong monolith.
public interface PcBuilderFacade {

    // Commerce (API-29): Thẩm định cấu hình đã lưu trước khi đưa vào giỏ hàng.
    ValidatedBuildDto validateBuildForPurchase(UUID customerId, UUID buildId);

    // Commerce (API-43/44): Checks ONE configuration, not a cart containing multiple PCs.
    // Missing components do not imply incompatibility. Commerce checks completeness for whole-PC purchases.
    // Multiple single-slot products (or quantity > 1) are rejected as invalid composition.
    CartCompatibilityResultDto validateCartItemsCompatibility(List<BuildLineItemDto> items);

    // Recommendation: Thẩm định nhanh một cấu hình do AI đề xuất.
    ValidatedBuildDto evaluateCandidateBuild(List<BuildLineItemDto> items, Long targetBudgetVnd);

    // Reporting (FR-33): Thống kê số lượt linh kiện được chọn trong các cấu hình cập nhật trong khoảng [from, to).
    List<BuildDemandDto> getTopSelectedComponents(Instant from, Instant to, int limit);
}
