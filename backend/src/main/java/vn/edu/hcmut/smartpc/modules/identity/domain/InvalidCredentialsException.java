package vn.edu.hcmut.smartpc.modules.identity.domain;

/** Dùng chung cho sai email và sai mật khẩu để không lộ email nào đã đăng ký. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Email hoặc mật khẩu không đúng.");
    }
}
