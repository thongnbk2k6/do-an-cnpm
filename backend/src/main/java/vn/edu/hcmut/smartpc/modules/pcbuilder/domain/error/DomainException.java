package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.List;

/**
 * Ngoại lệ nghiệp vụ; client nhận mã lỗi qua {@link ErrorCode}, còn message
 * dùng cho log.
 */
public class DomainException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final ErrorCode code;
    private final Map<String, Object> details;
    private final List<FieldIssue> fieldIssues;

    public DomainException(ErrorCode code, String message) {
        this(code, message, Map.of());
    }

    public DomainException(ErrorCode code, String message, Map<String, Object> details) {
        this(code, message, details, List.of());
    }

    public DomainException(ErrorCode code, String message, Map<String, Object> details,
                           List<FieldIssue> fieldIssues) {
        super(message);
        this.code = Objects.requireNonNull(code, "code");
        this.details = Collections.unmodifiableMap(new LinkedHashMap<>(details));
        this.fieldIssues = List.copyOf(fieldIssues);
    }

    public ErrorCode code() {
        return code;
    }

    public Map<String, Object> details() {
        return details;
    }

    public List<FieldIssue> fieldIssues() {
        return fieldIssues;
    }
}
