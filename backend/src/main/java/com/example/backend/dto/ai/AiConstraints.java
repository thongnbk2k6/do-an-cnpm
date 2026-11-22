package com.example.backend.dto.ai;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.util.ArrayList;
import java.util.List;

/**
 * Ràng buộc build trích từ câu mô tả của khách (FR-AI-02).
 * Mọi trường đều có thể null khi chưa biết; budget và purpose là bắt buộc trước khi tạo build.
 *
 * @param budget     ngân sách, VND
 * @param cpuBrand   "AMD" | "Intel" | null
 * @param gpuBrand   "NVIDIA" | "AMD" | null
 * @param resolution "1080p" | "1440p" | "4K" | null
 * @param priorities ưu tiên tự do, ví dụ "GPU", "Chạy êm", "Nhỏ gọn"
 * @param owned      mã category khách đã có, sẽ không chọn (ví dụ "STORAGE", "CASE")
 */
public record AiConstraints(
        @Min(5_000_000) @Max(200_000_000) Long budget,
        Purpose purpose,
        @Pattern(regexp = "AMD|Intel") String cpuBrand,
        @Pattern(regexp = "NVIDIA|AMD") String gpuBrand,
        @Pattern(regexp = "1080p|1440p|4K") String resolution,
        List<String> priorities,
        List<String> owned
) {
    public static final List<String> REQUIRED = List.of("budget", "purpose");

    public AiConstraints {
        priorities = priorities == null ? List.of() : List.copyOf(priorities);
        owned = owned == null ? List.of() : List.copyOf(owned);
    }

    /** Các trường bắt buộc còn thiếu (AI-04). */
    public List<String> missing() {
        List<String> result = new ArrayList<>();
        if (budget == null) result.add("budget");
        if (purpose == null) result.add("purpose");
        return List.copyOf(result);
    }

    @JsonIgnore
    public boolean isComplete() {
        return missing().isEmpty();
    }

    /** Ghép lượt trả lời mới lên ràng buộc lượt trước: trường nào lượt mới có thì đè. */
    public AiConstraints mergeOnto(AiConstraints previous) {
        if (previous == null) return this;
        return new AiConstraints(
                budget != null ? budget : previous.budget,
                purpose != null ? purpose : previous.purpose,
                cpuBrand != null ? cpuBrand : previous.cpuBrand,
                gpuBrand != null ? gpuBrand : previous.gpuBrand,
                resolution != null ? resolution : previous.resolution,
                !priorities.isEmpty() ? priorities : previous.priorities,
                !owned.isEmpty() ? owned : previous.owned);
    }
}
