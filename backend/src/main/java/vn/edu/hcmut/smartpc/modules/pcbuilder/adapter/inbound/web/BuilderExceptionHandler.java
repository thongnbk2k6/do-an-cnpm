package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.web;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.shared.web.ApiError;

@RestControllerAdvice(basePackageClasses = {BuildController.class, AdminRuleController.class})
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BuilderExceptionHandler extends ResponseEntityExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(BuilderExceptionHandler.class);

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

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {
        String field = exception instanceof MethodArgumentTypeMismatchException mismatch
                ? mismatch.getName() : "parameter";
        ApiError body = new ApiError("VALIDATION_FAILED", "Tham số trên đường dẫn hoặc chuỗi truy vấn không đúng định dạng.",
                List.of(new ApiError.FieldError(field, "Giá trị không đúng định dạng.")), Instant.now());
        return handleExceptionInternal(exception, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var details = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldError(error.getField(),
                        Objects.toString(error.getDefaultMessage(), "Giá trị không hợp lệ."))).toList();
        return handleExceptionInternal(exception,
                new ApiError("VALIDATION_FAILED", "Dữ liệu đầu vào không hợp lệ.", details, Instant.now()),
                headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, ApiError.of("INVALID_JSON", "Nội dung JSON không hợp lệ."),
                headers, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> unexpectedError(Exception exception, WebRequest request) throws Exception {
        // Để Spring Security tự xử lý lỗi xác thực và phân quyền, không đổi chúng thành 500.
        if (exception instanceof AccessDeniedException || exception instanceof AuthenticationException) {
            throw exception;
        }
        return handleExceptionInternal(exception, null, HttpHeaders.EMPTY, HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
                                                            HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            LOG.error("Unexpected PC Builder error while handling {}", request.getDescription(false), exception);
            body = ApiError.of("INTERNAL_ERROR", "Đã xảy ra lỗi hệ thống. Vui lòng thử lại sau.");
        } else if (!(body instanceof ApiError)) {
            body = ApiError.of("REQUEST_FAILED", "Không thể xử lý yêu cầu.");
        }
        return super.handleExceptionInternal(exception, body, headers, status, request);
    }
}
