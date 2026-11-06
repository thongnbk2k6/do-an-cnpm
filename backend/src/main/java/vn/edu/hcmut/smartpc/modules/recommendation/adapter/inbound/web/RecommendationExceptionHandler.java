package vn.edu.hcmut.smartpc.modules.recommendation.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.shared.web.ApiError;

@RestControllerAdvice(assignableTypes = RecommendationController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RecommendationExceptionHandler {
    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiError> domainError(DomainException ex) {
        HttpStatus status = switch (ex.code().kind()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case RULE_VIOLATION, UNPROCESSABLE -> HttpStatus.UNPROCESSABLE_ENTITY;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
        };
        List<ApiError.FieldError> details = ex.fieldIssues().stream()
                .map(issue -> new ApiError.FieldError(issue.field(), issue.message())).toList();
        return ResponseEntity.status(status).body(new ApiError(ex.code().name(), ex.getMessage(), details, Instant.now()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> invalidParameter(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(new ApiError("VALIDATION_FAILED", "Tham số trên đường dẫn hoặc chuỗi truy vấn không hợp lệ.",
                List.of(new ApiError.FieldError(ex.getName(), "Giá trị không đúng định dạng.")), Instant.now()));
    }
}
