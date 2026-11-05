package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error;

/**
 * Phân loại lỗi độc lập HTTP. Ánh xạ sang status code (400/403/404/409/422) nằm
 * ở adapter.in.web.
 */
public enum ErrorKind {
    INVALID, NOT_FOUND, CONFLICT, RULE_VIOLATION, UNPROCESSABLE, FORBIDDEN
}
