package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;

import com.example.backend.entity.Category;
import com.example.backend.entity.Product;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CompatibilityServiceTest {
    private final CompatibilityService service = TestCompatibilityRules.service();

    private Product product(String category, Map<String, Object> specifications) {
        return new Product(UUID.randomUUID(), UUID.randomUUID().toString(), category, "Brand",
                null, 100, 1, null, new Category(UUID.randomUUID(), category, category), specifications);
    }

    @Test
    void reportsMatchingSocketAndMismatchedRam() {
        Product cpu = product("CPU", Map.of("socket", "am5"));
        Product board = product("MAINBOARD", Map.of("socket", "AM5", "ramType", "DDR5"));
        Product ram = product("RAM", Map.of("ramType", "DDR4"));

        var results = service.check(List.of(cpu, board, ram));

        assertEquals("PASS", results.get(0).status());
        assertEquals("WARNING", results.get(1).status());
        assertTrue(results.get(1).message().contains("DDR4 / DDR5"));
    }

    @Test
    void reportsUnknownForMissingSpecificationAndSkipsAbsentParts() {
        Product cpu = product("CPU", Map.of());
        Product board = product("MAINBOARD", Map.of("socket", "AM5"));

        var results = service.check(List.of(cpu, board));

        assertEquals(1, results.size());
        assertEquals("UNKNOWN", results.get(0).status());
        assertTrue(service.check(List.of(cpu)).isEmpty());
    }

    private CompatibilityService.CompatibilityResult power(List<Product> parts) {
        return service.check(parts).stream().filter(r -> r.rule().equals("PSU_POWER_BUDGET")).findFirst().orElse(null);
    }

    @Test
    void warnsWhenPsuIsBelowEstimatedPowerDraw() {
        Product cpu = product("CPU", Map.of("tdpW", 125));
        Product gpu = product("GPU", Map.of("tdpW", 220, "recommendedPsuW", 650));
        Product psu = product("PSU", Map.of("wattage", 650));

        // (125 + 220 + 100) × 1.2 = 534 ≤ 650: đạt
        var ok = power(List.of(cpu, gpu, psu));
        assertEquals("PASS", ok.status());
        assertTrue(ok.message().contains("534W"));

        // GPU 300W: (125 + 300 + 100) × 1.2 = 630 > 600 dù nguồn ≥ mức khuyến nghị 550W của GPU
        Product bigGpu = product("GPU", Map.of("tdpW", 300, "recommendedPsuW", 550));
        var low = power(List.of(cpu, bigGpu, product("PSU", Map.of("wattage", 600))));
        assertEquals("WARNING", low.status());
        assertTrue(low.message().contains("630W"));
    }

    @Test
    void checksBuildWithoutDiscreteGpu() {
        Product cpu = product("CPU", Map.of("tdpW", 125));
        // (125 + 100) × 1.2 = 270 > 250
        assertEquals("WARNING", power(List.of(cpu, product("PSU", Map.of("wattage", 250)))).status());
        assertEquals("PASS", power(List.of(cpu, product("PSU", Map.of("wattage", 300)))).status());
    }

    @Test
    void powerRuleIsUnknownWithoutDataAndSkippedWithoutPsuOrConsumers() {
        Product psu = product("PSU", Map.of("wattage", 650));
        assertEquals("UNKNOWN", power(List.of(product("CPU", Map.of()), psu)).status());
        assertEquals("UNKNOWN", power(List.of(product("CPU", Map.of("tdpW", 65)), product("PSU", Map.of()))).status());
        assertNull(power(List.of(product("CPU", Map.of("tdpW", 65)))));
        assertNull(power(List.of(psu, product("RAM", Map.of("ramType", "DDR5")))));
    }
}
