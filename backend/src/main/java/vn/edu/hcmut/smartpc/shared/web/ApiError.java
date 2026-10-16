package vn.edu.hcmut.smartpc.shared.web;

import java.time.Instant;
import java.util.List;

/** Proposed error envelope for first-party JSON APIs; provider callbacks use provider contracts. */
public record ApiError(String code, String message, List<FieldError> details, Instant timestamp) {
    public static ApiError of(String code, String message) {
        return new ApiError(code, message, List.of(), Instant.now());
    }
    public record FieldError(String field, String message) { }
}
