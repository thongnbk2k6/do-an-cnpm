package com.example.backend.controller;

import com.example.backend.dto.ai.AiBuildRequest;
import com.example.backend.dto.ai.AiBuildResponse;
import com.example.backend.dto.ai.ExtractRequest;
import com.example.backend.dto.ai.ExtractResponse;
import com.example.backend.service.RecommendationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** AI Builder (UC-02). Khách vãng lai cũng dùng được. */
@RestController
@RequestMapping("/api/v1/ai")
public class AiBuilderController {
    private final RecommendationService service;

    public AiBuilderController(RecommendationService service) {
        this.service = service;
    }

    /** Trích ràng buộc từ câu tự nhiên. Luôn 200, kể cả khi AI lỗi (status = FALLBACK). */
    @PostMapping("/constraints")
    public ExtractResponse extract(@Valid @RequestBody ExtractRequest request) {
        return service.extract(request);
    }

    /** Tạo build từ ràng buộc đã xác nhận hoặc từ Guided Form. Không gọi LLM. */
    @PostMapping("/builds")
    public AiBuildResponse build(@Valid @RequestBody AiBuildRequest request) {
        return service.recommend(request.constraints());
    }
}
