package com.example.backend.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.example.backend.entity.CompatibilityRule;
import com.example.backend.repository.CompatibilityRuleRepository;
import java.util.List;
import java.util.Map;

/** CompatibilityService dùng bộ rule giống seed 006, không cần DB. */
final class TestCompatibilityRules {
    private TestCompatibilityRules() {}

    static List<CompatibilityRule> seedRules() {
        return List.of(
                rule("CPU_MAINBOARD_SOCKET", "MATCH", "Socket CPU và mainboard", null, "CPU", "socket", "MAINBOARD", "socket"),
                rule("PSU_WATTAGE", "AT_LEAST", "Công suất nguồn so với mức khuyến nghị của GPU", "W", "PSU", "wattage", "GPU", "recommendedPsuW"),
                rule("RAM_MAINBOARD_TYPE", "MATCH", "Loại RAM và mainboard", null, "RAM", "ramType", "MAINBOARD", "ramType"));
    }

    static CompatibilityService service() {
        CompatibilityRuleRepository repository = mock(CompatibilityRuleRepository.class);
        when(repository.findByActiveTrueOrderByNameAsc()).thenReturn(seedRules());
        return new CompatibilityService(repository);
    }

    private static CompatibilityRule rule(String name, String type, String label, String unit,
                                          String leftCategory, String leftSpec, String rightCategory, String rightSpec) {
        var params = new java.util.HashMap<String, Object>();
        params.put("type", type);
        params.put("label", label);
        if (unit != null) params.put("unit", unit);
        params.put("left", Map.of("category", leftCategory, "spec", leftSpec));
        params.put("right", Map.of("category", rightCategory, "spec", rightSpec));
        return new CompatibilityRule(name, CompatibilityRule.Severity.WARNING, params);
    }
}
