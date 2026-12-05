package com.example.backend.controller;

import com.example.backend.dto.crm.UnsubscribeResponse;
import com.example.backend.service.CrmProfileService;
import com.example.backend.service.UnsubscribeTokens;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * Hủy đăng ký email gợi ý bằng 1 chạm, không cần đăng nhập. Token có chữ ký HMAC nằm trong link email.
 * Hai nơi gọi: trang /unsubscribe của frontend, và nút "Hủy đăng ký" của Gmail / Yahoo
 * (header List-Unsubscribe-Post, RFC 8058: POST thân "List-Unsubscribe=One-Click", token trên query string).
 * Chỉ nhận POST: trình quét link của hộp thư (GET) không vô tình hủy giúp khách.
 */
@RestController
@RequestMapping("/api/v1/marketing")
public class UnsubscribeController {
    private final UnsubscribeTokens tokens;
    private final CrmProfileService profiles;

    public UnsubscribeController(UnsubscribeTokens tokens, CrmProfileService profiles) {
        this.tokens = tokens;
        this.profiles = profiles;
    }

    @PostMapping("/unsubscribe")
    public UnsubscribeResponse unsubscribe(@RequestParam String token) {
        UUID customerId = tokens.verify(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link hủy đăng ký không hợp lệ"));
        profiles.setMarketingOptIn(customerId, false);
        return new UnsubscribeResponse(true);
    }
}
