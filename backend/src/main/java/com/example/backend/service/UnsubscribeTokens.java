package com.example.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Token hủy đăng ký 1 chạm trong email gợi ý: "{customerId base64url}.{HMAC-SHA256 base64url}".
 * Không cần đăng nhập; không ai tự tạo được token cho khách khác vì không có khoá bí mật.
 * Token không hết hạn: link trong email cũ vẫn phải hủy được (yêu cầu của Gmail / Yahoo với email hàng loạt).
 */
@Component
public class UnsubscribeTokens {
    private static final String PURPOSE = "marketing-unsubscribe:";
    private static final Base64.Encoder ENC = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DEC = Base64.getUrlDecoder();

    private final byte[] secret;

    /** Không đặt (hoặc để rỗng, như docker compose truyền khi thiếu biến) UNSUBSCRIBE_SECRET → dùng JWT secret. */
    public UnsubscribeTokens(@Value("${app.marketing.unsubscribe-secret:}") String secret,
                             @Value("${app.jwt.secret}") String jwtSecret) {
        String key = secret == null || secret.isBlank() ? jwtSecret : secret;
        if (key == null || key.length() < 16) {
            throw new IllegalStateException("app.marketing.unsubscribe-secret must be at least 16 characters");
        }
        this.secret = key.getBytes(StandardCharsets.UTF_8);
    }

    public String issue(UUID customerId) {
        String id = customerId.toString();
        return ENC.encodeToString(id.getBytes(StandardCharsets.UTF_8)) + "." + ENC.encodeToString(sign(id));
    }

    /** Token hợp lệ → id khách; sai định dạng hoặc sai chữ ký → empty. */
    public Optional<UUID> verify(String token) {
        if (token == null) return Optional.empty();
        int dot = token.indexOf('.');
        if (dot <= 0 || dot == token.length() - 1) return Optional.empty();
        try {
            String id = new String(DEC.decode(token.substring(0, dot)), StandardCharsets.UTF_8);
            byte[] given = DEC.decode(token.substring(dot + 1));
            // So sánh thời gian hằng số: không lộ chữ ký đúng qua thời gian phản hồi.
            if (!MessageDigest.isEqual(sign(id), given)) return Optional.empty();
            return Optional.of(UUID.fromString(id));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private byte[] sign(String customerId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal((PURPOSE + customerId).getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }
}
