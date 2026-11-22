package com.example.backend.dto.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;

/** Body của POST /ai/builds: ràng buộc đã được khách xác nhận (hoặc gửi từ Guided Form). */
public record AiBuildRequest(@NotNull @Valid AiConstraints constraints) {

    @AssertTrue(message = "budget và purpose là bắt buộc")
    public boolean isConstraintsComplete() {
        return constraints == null || constraints.isComplete();
    }
}
