package com.example.backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.example.backend.dto.ai.AiBuildResponse;
import com.example.backend.dto.ai.AiConstraints;
import com.example.backend.dto.ai.ExtractRequest;
import com.example.backend.dto.ai.ExtractResponse;
import com.example.backend.dto.ai.Purpose;
import com.example.backend.entity.Category;
import com.example.backend.entity.Product;
import com.example.backend.integration.llm.LlmException;
import com.example.backend.integration.llm.LlmGateway;
import com.example.backend.repository.ProductRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class RecommendationServiceTest {
    private static final long M = 1_000_000L;
    private final Map<String, Category> categories = new HashMap<>();
    private final ProductRepository repository = mock(ProductRepository.class);

    // ------------------------------------------------------------------ extract (bước 4)

    private RecommendationService withLlm(LlmGateway llm) {
        return new RecommendationService(llm, JsonMapper.builder().build(), repository, TestCompatibilityRules.service());
    }

    private ExtractRequest prompt(String text) {
        return new ExtractRequest(text, null);
    }

    @Test
    void extractsConstraintsFromValidJson() {
        var service = withLlm((system, user) ->
                "{\"budget\":25000000,\"purpose\":\"GAMING\",\"cpuBrand\":\"AMD\",\"resolution\":\"1440p\",\"priorities\":[],\"owned\":[]}");

        ExtractResponse res = service.extract(prompt("PC gaming 1440p 25 triệu, thích AMD"));

        assertEquals(ExtractResponse.Status.NEEDS_CONFIRMATION, res.status());
        assertEquals(25_000_000L, res.constraints().budget());
        assertEquals(Purpose.GAMING, res.constraints().purpose());
        assertEquals("AMD", res.constraints().cpuBrand());
        assertEquals("1440p", res.constraints().resolution());
    }

    @Test
    void toleratesLooselyFormattedLlmOutput() {
        var service = withLlm((system, user) ->
                "```json\n{\"budget\":\"25000000\",\"purpose\":\"gaming\",\"cpuBrand\":\"intel\",\"resolution\":\"2K\","
                        + "\"owned\":[\"storage\",\"monitor\"]}\n```");

        AiConstraints c = service.extract(prompt("...")).constraints();

        assertEquals(25_000_000L, c.budget());
        assertEquals(Purpose.GAMING, c.purpose());
        assertEquals("Intel", c.cpuBrand());
        assertEquals("1440p", c.resolution());
        assertEquals(List.of("STORAGE"), c.owned());
    }

    @Test
    void asksForBudgetWhenMissing() {
        var service = withLlm((system, user) -> "{\"budget\":null,\"purpose\":\"GAMING\"}");

        ExtractResponse res = service.extract(prompt("PC chơi game"));

        assertEquals(ExtractResponse.Status.NEEDS_INFO, res.status());
        assertEquals(List.of("budget"), res.missing());
        assertTrue(res.question().toLowerCase().contains("ngân sách"));
    }

    @Test
    void dropsOutOfRangeBudgetAndAsksAgain() {
        var service = withLlm((system, user) -> "{\"budget\":25,\"purpose\":\"GAMING\"}");

        assertEquals(ExtractResponse.Status.NEEDS_INFO, service.extract(prompt("25")).status());
    }

    @Test
    void mergesAnswerWithPreviousConstraints() {
        var service = withLlm((system, user) -> "{\"budget\":15000000}");
        var previous = new AiConstraints(null, Purpose.GAMING, null, null, null, null, null);

        ExtractResponse res = service.extract(new ExtractRequest("15 triệu", previous));

        assertEquals(ExtractResponse.Status.NEEDS_CONFIRMATION, res.status());
        assertEquals(15_000_000L, res.constraints().budget());
        assertEquals(Purpose.GAMING, res.constraints().purpose());
    }

    @Test
    void fallsBackWhenLlmFails() {
        var service = withLlm((system, user) -> { throw new LlmException("timeout"); });

        ExtractResponse res = service.extract(prompt("PC gaming 25 triệu"));

        assertEquals(ExtractResponse.Status.FALLBACK, res.status());
        assertEquals("PC gaming 25 triệu", res.prompt());
    }

    @Test
    void fallsBackWhenLlmReturnsGarbage() {
        assertEquals(ExtractResponse.Status.FALLBACK,
                withLlm((system, user) -> "xin lỗi, tôi không hiểu").extract(prompt("...")).status());
        assertEquals(ExtractResponse.Status.FALLBACK,
                withLlm((system, user) -> "[1,2,3]").extract(prompt("...")).status());
    }

    // ------------------------------------------------------------------ recommend (bước 5)

    private Product product(String category, String name, String brand, long price, Map<String, Object> specs) {
        Category cat = categories.computeIfAbsent(category, code -> new Category(UUID.randomUUID(), code, code));
        return new Product(UUID.randomUUID(), name, name, brand, null, price, 5, null, cat, specs);
    }

    /** Catalog giống seed 006, giá đặt tay. */
    private List<Product> catalog() {
        List<Product> list = new ArrayList<>();
        list.add(product("CPU", "Ryzen 5 7600", "AMD", 5_500_000, Map.of("socket", "AM5", "cores", 6, "threads", 12, "tdpW", 65, "integratedGraphics", true)));
        list.add(product("CPU", "Ryzen 7 7800X3D", "AMD", 10_500_000, Map.of("socket", "AM5", "cores", 8, "threads", 16, "tdpW", 120, "integratedGraphics", true)));
        list.add(product("CPU", "Core i5-14400F", "Intel", 4_500_000, Map.of("socket", "LGA1700", "cores", 10, "threads", 16, "tdpW", 65, "integratedGraphics", false)));
        list.add(product("CPU", "Core i7-14700K", "Intel", 10_000_000, Map.of("socket", "LGA1700", "cores", 20, "threads", 28, "tdpW", 125, "integratedGraphics", true)));
        list.add(product("MAINBOARD", "B650M", "Gigabyte", 3_500_000, Map.of("socket", "AM5", "chipset", "B650", "ramType", "DDR5", "formFactor", "mATX")));
        list.add(product("MAINBOARD", "B760M", "ASUS", 3_200_000, Map.of("socket", "LGA1700", "chipset", "B760", "ramType", "DDR5", "formFactor", "mATX")));
        list.add(product("MAINBOARD", "H610M", "ASUS", 1_800_000, Map.of("socket", "LGA1700", "chipset", "H610", "ramType", "DDR4", "formFactor", "mATX")));
        list.add(product("MAINBOARD", "Z790", "MSI", 6_500_000, Map.of("socket", "LGA1700", "chipset", "Z790", "ramType", "DDR5", "formFactor", "ATX")));
        list.add(product("RAM", "DDR4 16GB", "G.Skill", 1_000_000, Map.of("ramType", "DDR4", "capacityGB", 16, "speedMHz", 3200)));
        list.add(product("RAM", "DDR5 32GB", "Kingston", 2_600_000, Map.of("ramType", "DDR5", "capacityGB", 32, "speedMHz", 5600)));
        list.add(product("RAM", "DDR5 64GB", "Corsair", 5_500_000, Map.of("ramType", "DDR5", "capacityGB", 64, "speedMHz", 6000)));
        list.addAll(gpus());
        list.add(product("STORAGE", "NVMe 500GB", "WD", 1_200_000, Map.of("type", "NVMe", "capacityGB", 500)));
        list.add(product("STORAGE", "NVMe 1TB", "Samsung", 2_600_000, Map.of("type", "NVMe", "capacityGB", 1000)));
        list.add(product("STORAGE", "HDD 2TB", "Seagate", 1_500_000, Map.of("type", "HDD", "capacityGB", 2000)));
        list.add(product("PSU", "500W", "Deepcool", 900_000, Map.of("wattage", 500, "efficiency", "80 Plus Bronze")));
        list.add(product("PSU", "650W", "Cooler Master", 1_400_000, Map.of("wattage", 650, "efficiency", "80 Plus Bronze")));
        list.add(product("PSU", "850W", "Corsair", 3_000_000, Map.of("wattage", 850, "efficiency", "80 Plus Gold")));
        list.add(product("CASE", "Mid Tower", "NZXT", 2_000_000, Map.of("type", "Mid Tower", "formFactors", List.of("ATX", "mATX"), "maxGpuLengthMm", 365)));
        list.add(product("CASE", "Mini Tower", "Xigmatek", 1_000_000, Map.of("type", "Mini Tower", "formFactors", List.of("mATX"), "maxGpuLengthMm", 260)));
        list.add(product("COOLER", "AK400", "Deepcool", 800_000, Map.of("type", "Air", "sockets", List.of("LGA1700", "AM5"))));
        list.add(product("COOLER", "AIO 240", "NZXT", 2_600_000, Map.of("type", "AIO", "sockets", List.of("LGA1700", "AM5"))));
        return list;
    }

    private List<Product> gpus() {
        return List.of(
                product("GPU", "RTX 4060", "ASUS", 8_000_000, Map.of("chipset", "RTX 4060", "vramGB", 8, "tdpW", 115, "lengthMm", 227, "recommendedPsuW", 550)),
                product("GPU", "RTX 4070 SUPER", "MSI", 16_500_000, Map.of("chipset", "RTX 4070 SUPER", "vramGB", 12, "tdpW", 220, "lengthMm", 242, "recommendedPsuW", 650)),
                product("GPU", "RX 7800 XT", "Sapphire", 13_500_000, Map.of("chipset", "RX 7800 XT", "vramGB", 16, "tdpW", 263, "lengthMm", 280, "recommendedPsuW", 700)),
                product("GPU", "RTX 3060", "Gigabyte", 7_000_000, Map.of("chipset", "RTX 3060", "vramGB", 12, "tdpW", 170, "lengthMm", 282, "recommendedPsuW", 550)));
    }

    private AiBuildResponse recommend(List<Product> catalog, AiConstraints constraints) {
        when(repository.findAllActiveInStock()).thenReturn(catalog);
        return withLlm((s, u) -> { throw new AssertionError("recommend must not call the LLM"); }).recommend(constraints);
    }

    private static AiConstraints gaming(long budget, String cpuBrand) {
        return new AiConstraints(budget, Purpose.GAMING, cpuBrand, null, "1440p", null, null);
    }

    private static Map<String, AiBuildResponse.Item> byCategory(AiBuildResponse build) {
        Map<String, AiBuildResponse.Item> map = new HashMap<>();
        build.items().forEach(i -> map.put(i.category(), i));
        return map;
    }

    @Test
    void buildsCompatibleGamingPcWithinBudgetFromCatalogOnly() {
        List<Product> catalog = catalog();
        AiBuildResponse build = recommend(catalog, gaming(25 * M, "AMD"));
        Map<String, AiBuildResponse.Item> items = byCategory(build);

        assertTrue(build.valid(), () -> "issues=" + build.issues() + " unmet=" + build.unmet());
        assertEquals(8, build.items().size());
        assertTrue(build.total() <= 25 * M * 1.05);
        assertEquals(build.items().stream().mapToLong(AiBuildResponse.Item::price).sum(), build.total());
        var ids = catalog.stream().map(Product::getId).toList();
        assertTrue(build.items().stream().allMatch(i -> ids.contains(i.productId())), "only catalog products");
        assertTrue(items.get("CPU").name().startsWith("Ryzen"), "prefers AMD");
        assertEquals("B650M", items.get("MAINBOARD").name(), "same socket as CPU");
        assertTrue(items.get("RAM").name().startsWith("DDR5"), "same RAM type as board");
        assertNotEquals("500W", items.get("PSU").name(), "PSU covers GPU");
        assertNotEquals("HDD 2TB", items.get("STORAGE").name(), "prefers SSD");
        assertTrue(build.items().stream().allMatch(i -> i.reason() != null && !i.reason().isBlank()));
        assertFalse(build.tradeOffs().isEmpty());
        assertTrue(build.unmet().isEmpty());
    }

    @Test
    void cheaperBudgetGivesCheaperBuild() {
        long base = recommend(catalog(), gaming(25 * M, null)).total();
        long cheaper = recommend(catalog(), gaming(22 * M, null)).total();

        assertTrue(cheaper < base, "22tr build (" + cheaper + ") should be cheaper than 25tr build (" + base + ")");
    }

    @Test
    void reportsUnmetBudgetInsteadOfInventingProducts() {
        AiBuildResponse build = recommend(catalog(), gaming(8 * M, null));

        assertFalse(build.valid());
        assertTrue(build.total() > 8 * M);
        assertTrue(build.unmet().stream().anyMatch(u -> u.startsWith("Ngân sách")), () -> "unmet=" + build.unmet());
    }

    @Test
    void neverPicksUnderpoweredPsu() {
        List<Product> catalog = new ArrayList<>(catalog());
        catalog.removeIf(p -> p.getCategory().getCode().equals("PSU") && !p.getName().equals("500W"));
        catalog.removeIf(p -> p.getCategory().getCode().equals("GPU"));
        catalog.add(gpus().get(0)); // RTX 4060 cần 550W

        AiBuildResponse build = recommend(catalog, gaming(25 * M, null));

        assertFalse(byCategory(build).containsKey("PSU"));
        assertFalse(build.valid());
        assertTrue(build.unmet().stream().anyMatch(u -> u.contains("Nguồn")), () -> "unmet=" + build.unmet());
    }

    @Test
    void picksPsuLargeEnoughForEstimatedPowerDraw() {
        List<Product> catalog = new ArrayList<>(catalog());
        catalog.removeIf(p -> p.getCategory().getCode().equals("GPU"));
        // GPU chỉ khuyến nghị 500W nhưng tiêu thụ 300W: với CPU 65–125W cần (TDP CPU + 300 + 100) × 1.2 ≥ 558W.
        catalog.add(product("GPU", "Hungry GPU", "Test", 8_000_000,
                Map.of("chipset", "TEST", "vramGB", 12, "tdpW", 300, "lengthMm", 250, "recommendedPsuW", 500)));

        AiBuildResponse build = recommend(catalog, gaming(30 * M, null));

        assertTrue(byCategory(build).containsKey("PSU"));
        assertNotEquals("500W", byCategory(build).get("PSU").name());
        assertTrue(build.issues().stream().noneMatch(i -> i.rule().equals("PSU_POWER_BUDGET")),
                () -> "issues=" + build.issues());
    }

    @Test
    void officeBuildUsesIntegratedGraphicsAndSkipsOwnedParts() {
        var office = new AiConstraints(15 * M, Purpose.OFFICE, null, null, null, null, List.of("storage", "Màn hình"));

        AiBuildResponse build = recommend(catalog(), office);
        Map<String, AiBuildResponse.Item> items = byCategory(build);

        assertFalse(items.containsKey("GPU"));
        assertFalse(items.containsKey("STORAGE"));
        assertNotEquals("Core i5-14400F", items.get("CPU").name(), "CPU must have integrated graphics");
        assertTrue(build.tradeOffs().stream().anyMatch(t -> t.contains("đã có")));
    }

    @Test
    void emptyCatalogReturnsNoBuild() {
        AiBuildResponse build = recommend(List.of(), gaming(25 * M, null));

        assertTrue(build.items().isEmpty());
        assertFalse(build.valid());
        assertTrue(build.unmet().stream().anyMatch(u -> u.contains("Manual Builder")));
    }
}
