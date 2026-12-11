package com.example.backend.dto.compatibility;
import java.util.Map;
import java.util.UUID;
/** parameters giữ nguyên JSON đã lưu (type, label, left/right hoặc consumers/supply/baseW/margin). */
public record CompatibilityRuleResponse(UUID id, String name, String severity, boolean active, Map<String, Object> parameters) {}
