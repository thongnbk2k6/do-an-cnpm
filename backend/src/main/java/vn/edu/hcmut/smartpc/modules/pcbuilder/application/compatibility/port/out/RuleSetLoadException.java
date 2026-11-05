package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out;

/** Báo lỗi khi không thể nạp hoặc xác thực bộ rule mới. */
public final class RuleSetLoadException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RuleSetLoadException(String message) {
        super(message);
    }

    public RuleSetLoadException(String message, Throwable cause) {
        super(message, cause);
    }
}
