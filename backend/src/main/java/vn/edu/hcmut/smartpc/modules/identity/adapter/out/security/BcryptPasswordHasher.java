package vn.edu.hcmut.smartpc.modules.identity.adapter.out.security;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.identity.application.port.out.PasswordHasher;

/** BCrypt có salt riêng cho từng mật khẩu (NFR-11). Lưu ý BCrypt chỉ nhận tối đa 72 byte. */
@Component
class BcryptPasswordHasher implements PasswordHasher {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return encoder.matches(rawPassword, passwordHash);
    }
}
