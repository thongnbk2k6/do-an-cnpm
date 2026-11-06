package vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model;

import java.util.List;
import java.util.Map;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

public record PageSpec(int page, int size) {
    public static final int DEFAULT_SIZE = 20;
    public static final int MAX_SIZE = 50;

    public PageSpec {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new DomainException(BuildErrorCode.BUILD_INVALID_PAGE,
                    "Tham số phân trang không hợp lệ.", Map.of(), List.of(
                            new FieldIssue("page", "Số trang phải lớn hơn hoặc bằng 0."),
                            new FieldIssue("size", "Số kết quả mỗi trang phải nằm trong khoảng từ 1 đến 50.")));
        }
    }
}
