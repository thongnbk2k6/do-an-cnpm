package com.example.backend.dto.compatibility;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
/**
 * Tạo / sửa rule tương thích (FR-30). name chỉ dùng khi tạo (không đổi được vì AI dùng tên để biết linh kiện cần thay).
 * type MATCH / AT_LEAST: left, right; POWER_BUDGET: consumers, supply, baseW, margin.
 */
public record CompatibilityRuleRequest(
        @Pattern(regexp = "[A-Z][A-Z0-9_]{2,79}", message = "name: chữ in hoa, số và dấu _") String name,
        @NotBlank @Pattern(regexp = "WARNING|INFO") String severity,
        @NotBlank @Pattern(regexp = "MATCH|AT_LEAST|POWER_BUDGET") String type,
        @NotBlank @Size(max = 120) String label,
        @Size(max = 10) String unit,
        @Valid SpecRef left,
        @Valid SpecRef right,
        @Valid @Size(max = 6) List<SpecRef> consumers,
        @Valid SpecRef supply,
        BigDecimal baseW,
        BigDecimal margin) {}
