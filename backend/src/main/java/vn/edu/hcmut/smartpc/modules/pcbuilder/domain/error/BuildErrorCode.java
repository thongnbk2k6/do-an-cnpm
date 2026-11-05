package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error;

public enum BuildErrorCode implements ErrorCode {
    BUILD_DUPLICATE_PRODUCT(ErrorKind.INVALID),
    BUILD_COMPOSITION_INVALID(ErrorKind.UNPROCESSABLE),
    BUILD_PRODUCT_UNKNOWN(ErrorKind.UNPROCESSABLE),
    BUILD_ITEM_NOT_IN_REQUEST(ErrorKind.INVALID),
    BUILD_INVALID_BUDGET(ErrorKind.INVALID),
    BUILD_TOTAL_OVERFLOW(ErrorKind.UNPROCESSABLE),
    BUILD_NOT_FOUND(ErrorKind.NOT_FOUND),
    BUILD_ITEM_NOT_FOUND(ErrorKind.NOT_FOUND),
    BUILD_INVALID_UPDATE(ErrorKind.INVALID),
    BUILD_INVALID_PAGE(ErrorKind.INVALID),
    BUILD_INVALID_VERSION(ErrorKind.INVALID),
    CONCURRENT_UPDATE(ErrorKind.CONFLICT),
    BUILD_NOT_PURCHASABLE(ErrorKind.UNPROCESSABLE),
    VALIDATION_FAILED(ErrorKind.INVALID);

    private final ErrorKind kind;

    BuildErrorCode(ErrorKind kind) {
        this.kind = kind;
    }

    @Override
    public ErrorKind kind() {
        return kind;
    }
}
