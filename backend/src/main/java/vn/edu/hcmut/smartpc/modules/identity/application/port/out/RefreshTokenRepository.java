package vn.edu.hcmut.smartpc.modules.identity.application.port.out;

import java.util.Optional;
import vn.edu.hcmut.smartpc.modules.identity.domain.RefreshToken;

public interface RefreshTokenRepository {
    /** Thêm token mới hoặc lưu thay đổi (ví dụ đã revoke) của token có sẵn. */
    void save(RefreshToken token);

    Optional<RefreshToken> findByTokenHash(String tokenHash);
}
