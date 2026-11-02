package vn.edu.hcmut.smartpc.modules.identity.domain;

public class EmailAlreadyUsedException extends RuntimeException {
    public EmailAlreadyUsedException() {
        super("Email đã được sử dụng.");
    }
}
