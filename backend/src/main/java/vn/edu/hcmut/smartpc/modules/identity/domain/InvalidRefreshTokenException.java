package vn.edu.hcmut.smartpc.modules.identity.domain;

public class InvalidRefreshTokenException extends RuntimeException {
    public InvalidRefreshTokenException() {
        super("Refresh token không hợp lệ hoặc đã hết hạn.");
    }
}
