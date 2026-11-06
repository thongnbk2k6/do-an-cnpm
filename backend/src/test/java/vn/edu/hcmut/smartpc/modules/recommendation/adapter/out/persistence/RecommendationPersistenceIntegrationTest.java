package vn.edu.hcmut.smartpc.modules.recommendation.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.test.context.support.DirtiesContextTestExecutionListener;
import org.springframework.test.context.web.ServletTestExecutionListener;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import vn.edu.hcmut.smartpc.modules.catalog.api.CatalogRecommendationApi;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.*;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.*;
import vn.edu.hcmut.smartpc.modules.recommendation.application.service.RecommendationService;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.*;

@SpringBootTest(properties = "smartpc.recommendation.ai.base-url=")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@TestExecutionListeners(listeners = {ServletTestExecutionListener.class, DependencyInjectionTestExecutionListener.class,
        DirtiesContextTestExecutionListener.class}, inheritListeners = false)
class RecommendationPersistenceIntegrationTest {
    private static PostgreSQLContainer<?> postgres;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        String localUrl = System.getProperty("test.postgres.url");
        if (localUrl == null) {
            postgres = new PostgreSQLContainer<>("postgres:16-alpine");
            postgres.start();
            properties.add("spring.datasource.url", postgres::getJdbcUrl);
            properties.add("spring.datasource.username", postgres::getUsername);
            properties.add("spring.datasource.password", postgres::getPassword);
        } else {
            properties.add("spring.datasource.url", () -> localUrl);
            properties.add("spring.datasource.username", () -> System.getProperty("test.postgres.user", "phase7"));
            properties.add("spring.datasource.password", () -> System.getProperty("test.postgres.password", ""));
        }
    }

    @AfterAll
    static void stopDatabase() {
        if (postgres != null) {
            postgres.stop();
        }
    }

    @Autowired RecommendationRequestRepository requests;
    @Autowired UnitOfWork transactions;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired CatalogRecommendationApi catalog;
    @Autowired CandidatePoolPort pools;
    @Autowired BuildEvaluationPort evaluations;
    @Autowired DataSource dataSource;

    @Test
    void upgradingExistingRequestsPreservesInputAndRequiresSafeFallback() {
        String schema = "recommendation_upgrade_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).target("4").load().migrate();
            UUID id = UUID.randomUUID();
            jdbc.update("INSERT INTO " + schema + ".recommendation_request(id, prompt, constraints, status) "
                    + "VALUES (?, ?, CAST(? AS jsonb), 'LEGACY')", id, "Keep this prompt", "{\"budgetVnd\":20000000}");
            Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema).load().migrate();
            var row = jdbc.queryForMap("SELECT prompt, status, version, constraints->>'budgetVnd' AS budget FROM "
                    + schema + ".recommendation_request WHERE id = ?", id);
            assertThat(row).containsEntry("prompt", "Keep this prompt").containsEntry("status", "FALLBACK")
                    .containsEntry("version", 0L).containsEntry("budget", "20000000");
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }

    @Test
    void jsonbRoundTripAndStaleWritesUseTheActualDatabaseVersion() {
        RecommendationRequest initial = RecommendationRequest.fromGuided(UUID.randomUUID(), null,
                new Constraints(20_000_000L, UseCase.GAMING, "1440p", List.of("AMD"), List.of(ProductCategory.GPU)),
                Instant.now()).withGuestTokenHash("a".repeat(64));
        RecommendationRequest stored = transactions.execute(() -> requests.insert(initial));
        assertThat(stored.version()).isZero();
        assertThat(jdbc.queryForObject("SELECT jsonb_typeof(constraints) FROM recommendation_request WHERE id = ?",
                String.class, stored.id())).isEqualTo("object");
        RecommendationRequest changed = stored.withResult(stored.constraints(), RecommendationStatus.NO_VALID_BUILD,
                new RecommendationResult(List.of(), 3), Instant.now());
        RecommendationRequest updated = transactions.execute(() -> requests.save(changed));
        assertThat(updated.version()).isEqualTo(1);
        RecommendationRequest loaded = transactions.execute(() -> requests.findById(stored.id()).orElseThrow());
        assertThat(loaded.constraints()).isEqualTo(initial.constraints());
        assertThat(loaded.guestTokenHash()).isEqualTo(initial.guestTokenHash());
        assertThat(loaded.result().repairIterations()).isEqualTo(3);
        assertThatThrownBy(() -> transactions.execute(() -> requests.save(changed)))
                .isInstanceOfSatisfying(DomainException.class,
                        ex -> assertThat(ex.code()).isEqualTo(RecommendationErrorCode.CONCURRENT_UPDATE));
        jdbc.update("DELETE FROM recommendation_request WHERE id = ?", stored.id());
        assertThatThrownBy(() -> transactions.execute(() -> requests.save(updated)))
                .isInstanceOf(DomainException.class);
    }

    @Test
    void disabledAiPreservesThePromptAndGuestAccessRequiresTheSecretToken() throws Exception {
        var response = mvc.perform(post("/api/v1/recommendation-requests").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"mode\":\"PROMPT\",\"prompt\":\"Gaming PC for 1440p\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FALLBACK"))
                .andExpect(jsonPath("$.prompt").value("Gaming PC for 1440p")).andReturn().getResponse();
        String id = json.readTree(response.getContentAsString()).get("id").asText();
        String token = response.getHeader("X-Guest-Token");
        assertThat(token).hasSize(64);
        assertThat(jdbc.queryForObject("SELECT guest_token_hash FROM recommendation_request WHERE id = ?",
                String.class, UUID.fromString(id))).isNotEqualTo(token);
        mvc.perform(get("/api/v1/recommendation-requests/{id}", id)).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/recommendation-requests/{id}", id).header("X-Guest-Token", "b".repeat(64)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/recommendation-requests/{id}", id).header("X-Guest-Token", token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.prompt").value("Gaming PC for 1440p"));
    }

    @Test
    void catalogRanksAndBoundsEachCategoryBeforeLoadingSpecs() {
        for (int index = 1; index <= 20; index++) {
            insertProduct(ProductCategory.CPU, index * 100_000L, 3, Map.of());
        }
        UUID outOfStock = insertProduct(ProductCategory.CPU, 2_000_000L, 0, Map.of());
        UUID tooExpensive = insertProduct(ProductCategory.CPU, 30_000_000L, 3, Map.of());
        var result = catalog.findRecommendationCandidates(Map.of("CPU", 2_000_000L), 8_000_000L, 15);
        assertThat(result).hasSize(15).allSatisfy(product -> {
            assertThat(product.availableQuantity()).isPositive();
            assertThat(product.brand()).isEqualTo("Test Brand");
            assertThat(product.id()).isNotIn(outOfStock, tooExpensive);
        });
    }

    @Test
    void orchestrationRepairsThroughTheRealFacadeAndPersistsCurrentPrices() {
        UUID cpu = insertProduct(ProductCategory.CPU, 6_000_000L, 10, Map.of("socket", "AM5",
                "cpu_max_sustained_power_w", "142", "integrated_gpu", "true", "cooler_included", "true"));
        UUID badCpu = insertProduct(ProductCategory.CPU, 5_000_000L, 10, Map.of("socket", "AM4",
                "cpu_max_sustained_power_w", "142", "integrated_gpu", "true", "cooler_included", "true"));
        List<CandidateLine> lines = new ArrayList<>();
        lines.add(new CandidateLine(ProductCategory.CPU, badCpu, 1));
        lines.add(new CandidateLine(ProductCategory.MOTHERBOARD, insertProduct(ProductCategory.MOTHERBOARD,
                3_000_000L, 10, Map.of("socket", "AM5", "memory_type", "DDR5", "form_factor", "ATX",
                        "memory_slots", "4", "max_memory_gb", "64", "nvme_m2_slots", "2", "sata_ports", "2")), 1));
        lines.add(new CandidateLine(ProductCategory.MEMORY, insertProduct(ProductCategory.MEMORY, 2_000_000L,
                10, Map.of("memory_type", "DDR5", "modules", "1", "capacity_gb", "16")), 1));
        lines.add(new CandidateLine(ProductCategory.STORAGE, insertProduct(ProductCategory.STORAGE, 2_000_000L,
                10, Map.of("form_factor", "M2", "interface", "PCIe", "protocol", "NVMe")), 1));
        lines.add(new CandidateLine(ProductCategory.PSU, insertProduct(ProductCategory.PSU, 1_000_000L,
                10, Map.of("wattage_w", "750", "form_factor", "ATX")), 1));
        lines.add(new CandidateLine(ProductCategory.CASE, insertProduct(ProductCategory.CASE, 1_000_000L,
                10, Map.of("max_motherboard_form_factor", "ATX", "psu_form_factor", "ATX")), 1));
        AiRecommenderPort ai = new AiRecommenderPort() {
            public Constraints extractConstraints(String prompt) { throw new UnsupportedOperationException(); }
            public AiProposal recommend(Constraints constraints, CandidatePool pool) {
                jdbc.update("UPDATE product SET price = 7000000 WHERE id = ?", cpu);
                return new AiProposal(List.of(new AiProposal.Candidate("Initial proposal", lines)));
            }
        };
        RecommendationService service = new RecommendationService(requests, ai, pools, evaluations, transactions,
                UUID::randomUUID, Clock.systemUTC());
        Constraints constraints = new Constraints(30_000_000L, UseCase.GAMING, null, List.of(), List.of());
        var start = service.start(new StartRecommendationCommand(null, Mode.GUIDED, null, constraints, "c".repeat(64)));
        var outcome = service.confirm(new ConstraintsCommand(start.id(), null, constraints, "c".repeat(64)));
        assertThat(outcome.status()).isEqualTo(RecommendationStatus.COMPLETED);
        assertThat(outcome.repairIterations()).isEqualTo(1);
        RecommendedBuild build = outcome.builds().get(0);
        assertThat(build.evaluation().valid()).isTrue();
        assertThat(build.items().get(0).productId()).isEqualTo(cpu);
        assertThat(build.items().get(0).unitPriceVnd()).isEqualTo(7_000_000L);
        assertThat(build.evaluation().totalPriceVnd()).isEqualTo(16_000_000L);
        var detail = service.get(new RequestRef(start.id(), null, "c".repeat(64)));
        assertThat(detail.builds()).isEqualTo(outcome.builds());
    }

    private UUID insertProduct(ProductCategory category, long price, int stock, Map<String, String> specs) {
        UUID categoryId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        jdbc.update("INSERT INTO category(id, name) VALUES (?, ?)", categoryId, category.name());
        jdbc.update("INSERT INTO product(id, sku, name, brand, price, stock_quantity, category_id) VALUES (?, ?, ?, ?, ?, ?, ?)",
                productId, productId.toString(), category.name() + " test product", "Test Brand", price, stock, categoryId);
        specs.forEach((key, value) -> {
            jdbc.update("INSERT INTO spec_definition(category_id, spec_key, value_type) VALUES (?, ?, 'STRING')", categoryId, key);
            jdbc.update("INSERT INTO product_spec(product_id, category_id, spec_key, value) VALUES (?, ?, ?, ?)",
                    productId, categoryId, key, value);
        });
        return productId;
    }

    @Test
    void aProductDeletedWhileWaitingForAiFallsBackInsteadOfReturningAStaleBuild() {
        UUID cpu = insertProduct(ProductCategory.CPU, 2_000_000L, 3, Map.of());
        AiRecommenderPort ai = new AiRecommenderPort() {
            public Constraints extractConstraints(String prompt) { throw new UnsupportedOperationException(); }
            public AiProposal recommend(Constraints constraints, CandidatePool pool) {
                assertThat(pool.contains(cpu)).isTrue();
                jdbc.update("DELETE FROM product WHERE id = ?", cpu);
                return new AiProposal(List.of(new AiProposal.Candidate("Original proposal",
                        List.of(new CandidateLine(ProductCategory.CPU, cpu, 1)))));
            }
        };
        RecommendationService service = new RecommendationService(requests, ai, pools, evaluations, transactions,
                UUID::randomUUID, Clock.systemUTC());
        Constraints constraints = new Constraints(8_000_000L, null, null, List.of(), List.of());
        var start = service.start(new StartRecommendationCommand(null, Mode.GUIDED, null, constraints, "d".repeat(64)));
        var outcome = service.confirm(new ConstraintsCommand(start.id(), null, constraints, "d".repeat(64)));
        assertThat(outcome.status()).isEqualTo(RecommendationStatus.FALLBACK);
        assertThat(outcome.constraints()).isEqualTo(constraints);
    }
}
