// Scoped exception handler mapping commerce and fulfillment exceptions to standard ApiError responses
package vn.edu.hcmut.smartpc.modules.commerce.adapter.inbound.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import vn.edu.hcmut.smartpc.shared.web.ApiError;

@RestControllerAdvice(basePackages = {
    "vn.edu.hcmut.smartpc.modules.commerce.adapter.inbound.web",
    "vn.edu.hcmut.smartpc.modules.fulfillment.adapter.inbound.web"
})
public class CommerceExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> handleIllegalArgument(IllegalArgumentException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Invalid request";
        boolean notFound = message.toLowerCase().contains("not found");
        HttpStatus status = notFound ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        String code = notFound ? "RESOURCE_NOT_FOUND" : "INVALID_ARGUMENT";
        return ResponseEntity.status(status).body(ApiError.of(code, message));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> handleIllegalState(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of("STATE_CONFLICT", ex.getMessage()));
    }

    @ExceptionHandler(SecurityException.class)
    public ResponseEntity<ApiError> handleSecurity(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError.of("ACCESS_DENIED", ex.getMessage()));
    }
}