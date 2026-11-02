package vn.edu.hcmut.smartpc.modules.identity.domain;

/** Chỉ ném sau khi mật khẩu đã đúng, để người đoán mò không biết tài khoản bị khóa. */
public class AccountDisabledException extends RuntimeException {
    public AccountDisabledException() {
        super("Tài khoản đã bị vô hiệu hóa.");
    }
}
