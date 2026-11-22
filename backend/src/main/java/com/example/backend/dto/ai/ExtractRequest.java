package com.example.backend.dto.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body của POST /ai/constraints.
 *
 * @param prompt   câu khách vừa gõ
 * @param previous ràng buộc đã có từ lượt trước (null ở lượt đầu); dùng cho hỏi thêm và tinh chỉnh
 */
public record ExtractRequest(
        @NotBlank @Size(max = 1000) String prompt,
        @Valid AiConstraints previous
) {}
