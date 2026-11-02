package vn.edu.hcmut.smartpc.shared.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl, Duration refreshTokenTtl) {
    public static final String ISSUER = "smart-pc-builder";

    public JwtProperties {
        // Không cho app chạy với khóa yếu: HS256 cần khóa ít nhất 256 bit.
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET phải dài ít nhất 32 byte.");
        }
        requirePositive(accessTokenTtl, "JWT_ACCESS_TOKEN_TTL");
        requirePositive(refreshTokenTtl, "JWT_REFRESH_TOKEN_TTL");
    }

    private static void requirePositive(Duration ttl, String name) {
        if (ttl == null || ttl.isNegative() || ttl.isZero()) {
            throw new IllegalStateException(name + " phải là khoảng thời gian dương, ví dụ PT15M.");
        }
    }
}
