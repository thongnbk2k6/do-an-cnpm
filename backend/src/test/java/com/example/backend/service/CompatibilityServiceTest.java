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
}
