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
                powerBudget(),
                rule("PSU_WATTAGE", "AT_LEAST", "Công suất nguồn so với mức khuyến nghị của GPU", "W", "PSU", "wattage", "GPU", "recommendedPsuW"),
                rule("RAM_MAINBOARD_TYPE", "MATCH", "Loại RAM và mainboard", null, "RAM", "ramType", "MAINBOARD", "ramType"));
    }

    /** Giống seed 021: (TDP CPU + TDP GPU + 100W) × 1.2 ≤ công suất nguồn. */
    static CompatibilityRule powerBudget() {
        var params = new java.util.HashMap<String, Object>();
        params.put("type", "POWER_BUDGET");
        params.put("label", "Công suất nguồn so với mức tiêu thụ ước tính");
        params.put("consumers", List.of(Map.of("category", "CPU", "spec", "tdpW"), Map.of("category", "GPU", "spec", "tdpW")));
        params.put("supply", Map.of("category", "PSU", "spec", "wattage"));
        params.put("baseW", 100);
        params.put("margin", 1.2);
        return new CompatibilityRule("PSU_POWER_BUDGET", CompatibilityRule.Severity.WARNING, params);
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
