package vn.edu.hcmut.smartpc.modules.pcbuilder.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildDemandDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.ValidatedBuildDto;

/** Các nghiệp vụ ổn định được cung cấp cho Commerce và Reporting. */
public interface PcBuilderFacade {

    /**
     * Kiểm tra quyền sở hữu và tính tương thích trước khi thêm cấu hình đã lưu vào giỏ hàng.
     * Phần triển khai từ chối cấu hình không hợp lệ hoặc thiếu dữ liệu trọng yếu.
     */
    ValidatedBuildDto validatedBuildForPurchase(UUID customerId, UUID buildId);

    /** Trả về các linh kiện được chọn nhiều nhất trong khoảng thời gian yêu cầu để phục vụ báo cáo. */
    List<BuildDemandDto> getTopSelectedComponents(Instant from, Instant to, int limit);
}
