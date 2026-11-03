package vn.edu.hcmut.smartpc.modules.identity.domain;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException() {
        super("Không tìm thấy người dùng.");
    }
}
