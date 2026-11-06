package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.shared.web.ApiError;

@RestControllerAdvice(basePackageClasses = {BuildController.class, AdminRuleController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BuilderExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiError> domainError(DomainException exception) {
        HttpStatus status = switch (exception.code().kind()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case RULE_VIOLATION, UNPROCESSABLE -> HttpStatus.UNPROCESSABLE_ENTITY;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
        };
        List<ApiError.FieldError> details = exception.fieldIssues().stream()
                .map(issue -> new ApiError.FieldError(issue.field(), issue.message())).toList();
        return ResponseEntity.status(status).body(new ApiError(exception.code().name(), exception.getMessage(),
                details, Instant.now()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> invalidPathParameter(MethodArgumentTypeMismatchException exception) {
        ApiError body = new ApiError("VALIDATION_FAILED", "A path or query parameter has an invalid format.",
                List.of(new ApiError.FieldError(exception.getName(), "Value has an invalid format.")), Instant.now());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}
