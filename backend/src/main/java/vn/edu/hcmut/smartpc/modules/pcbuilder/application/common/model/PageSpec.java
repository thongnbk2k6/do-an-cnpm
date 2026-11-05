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
                    "Invalid pagination parameters.", Map.of(), List.of(
                            new FieldIssue("page", "page must be zero or greater."),
                            new FieldIssue("size", "size must be between 1 and 50.")));
        }
    }
}
