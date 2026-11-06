package vn.edu.hcmut.smartpc.modules.recommendation.domain.model;

import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.ErrorCode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.ErrorKind;

public enum RecommendationErrorCode implements ErrorCode {
    RECOMMENDATION_FORBIDDEN(ErrorKind.FORBIDDEN),
    CONCURRENT_UPDATE(ErrorKind.CONFLICT),
    VALIDATION_FAILED(ErrorKind.INVALID),
    RECOMMENDATION_NOT_FOUND(ErrorKind.NOT_FOUND),
    RECOMMENDATION_INVALID_STATE(ErrorKind.CONFLICT),
    RECOMMENDATION_CONSTRAINT_MISSING(ErrorKind.UNPROCESSABLE),
    RECOMMENDATION_INVALID_INPUT(ErrorKind.INVALID);

    private final ErrorKind kind;

    RecommendationErrorCode(ErrorKind kind) {
        this.kind = kind;
    }

    @Override
    public ErrorKind kind() {
        return kind;
    }
}
