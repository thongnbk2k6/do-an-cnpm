package com.example.backend;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.backend.entity.*;
import com.example.backend.security.JwtService;
import com.example.backend.service.CompatibilityService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** Quản lý rule tương thích qua API (FR-30), trên PostgreSQL thật với dữ liệu seed; mỗi test rollback. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CompatibilityRuleIntegrationTest {
    private static final String URL = "/api/v1/admin/compatibility-rules";

    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired CompatibilityService compatibility;
    private final ObjectMapper json = new ObjectMapper();

    private String staff;
    private String customer;

    @BeforeEach
    void users() {
        String suffix = UUID.randomUUID().toString();
        var staffUser = new User(UUID.randomUUID(), "s-" + suffix + "@example.test", "Staff", "x", Role.STAFF);
        var customerUser = new User(UUID.randomUUID(), "c-" + suffix + "@example.test", "Customer", "x", Role.CUSTOMER);
        entityManager.persist(staffUser);
        entityManager.persist(customerUser);
        entityManager.persist(new Staff(staffUser, Set.of()));
        entityManager.persist(new Customer(customerUser, null));
        entityManager.flush();
        staff = "Bearer " + jwt.generateAccessToken(staffUser);
        customer = "Bearer " + jwt.generateAccessToken(customerUser);
    }

    private UUID product(String sku) {
        return jdbc.queryForObject("select id from products where sku = ?", UUID.class, sku);
    }

    private static String matchRule(String name, String leftCategory, String leftSpec, String rightCategory, String rightSpec) {
        return """
                {"name":"%s","severity":"WARNING","type":"MATCH","label":"Thử nghiệm",
                 "left":{"category":"%s","spec":"%s"},"right":{"category":"%s","spec":"%s"}}
                """.formatted(name, leftCategory, leftSpec, rightCategory, rightSpec);
    }

    @Test
    void staffCreatesUpdatesAndDeactivatesRuleWithAuditAndRuleSpecs() throws Exception {
        mvc.perform(get(URL).header("Authorization", customer)).andExpect(status().isForbidden());
        mvc.perform(get(URL).header("Authorization", staff))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'PSU_POWER_BUDGET')].parameters.type").value("POWER_BUDGET"));
        mvc.perform(get(URL + "/spec-options").header("Authorization", staff))
                .andExpect(jsonPath("$[?(@.category == 'CPU')].specs[?(@.key == 'tdpW')].valueType").value("NUMBER"));

        String body = mvc.perform(post(URL).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(matchRule("TEST_COOLER_SOCKET", "CPU", "socket", "MAINBOARD", "socket")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.parameters.left.category").value("CPU"))
                .andReturn().getResponse().getContentAsString();
        UUID id = UUID.fromString(json.readTree(body).get("id").asText());

        // Tên trùng → 409; quan hệ Checks được đồng bộ từ parameters.
        mvc.perform(post(URL).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                .content(matchRule("TEST_COOLER_SOCKET", "CPU", "socket", "MAINBOARD", "socket")))
                .andExpect(status().isConflict());
        entityManager.flush();
        assertEquals(List.of("CPU.socket", "MAINBOARD.socket"), jdbc.queryForList("""
                select c.code || '.' || rs.spec_key from rule_specs rs join categories c on c.id = rs.category_id
                where rs.rule_id = ? order by 1""", String.class, id));

        // Sửa thành AT_LEAST trên thông số số; không đổi được tên.
        String atLeast = """
                {"severity":"INFO","type":"AT_LEAST","label":"Nguồn ≥ TDP CPU","unit":"W",
                 "left":{"category":"PSU","spec":"wattage"},"right":{"category":"CPU","spec":"tdpW"}}""";
        mvc.perform(put(URL + "/" + id).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON).content(atLeast))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.severity").value("INFO"))
                .andExpect(jsonPath("$.parameters.type").value("AT_LEAST"));
        mvc.perform(put(URL + "/" + id).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content(atLeast.replace("{\"severity\"", "{\"name\":\"RENAMED_RULE\",\"severity\"")))
                .andExpect(status().isBadRequest());
        entityManager.flush();
        assertEquals(List.of("CPU.tdpW", "PSU.wattage"), jdbc.queryForList("""
                select c.code || '.' || rs.spec_key from rule_specs rs join categories c on c.id = rs.category_id
                where rs.rule_id = ? order by 1""", String.class, id));

        mvc.perform(patch(URL + "/" + id + "/status").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(jsonPath("$.active").value(false));
        entityManager.flush();
        assertTrue(compatibility.check(List.of(entityManager.find(Product.class, product("PSU-DC-500")),
                entityManager.find(Product.class, product("CPU-AMD-7600")))).stream()
                .noneMatch(r -> r.rule().equals("TEST_COOLER_SOCKET")), "rule đã tắt không còn được kiểm tra");

        assertEquals(List.of("COMPATIBILITY_RULE_CREATED", "COMPATIBILITY_RULE_UPDATED", "COMPATIBILITY_RULE_DEACTIVATED"),
                jdbc.queryForList("select action from audit_logs where resource_id = ? order by created_at",
                        String.class, id.toString()));
    }

    @Test
    void rejectsInvalidRules() throws Exception {
        // Thông số không tồn tại, cùng danh mục, AT_LEAST trên thông số chữ, severity ERROR, thiếu vế.
        String[] invalid = {
                matchRule("BAD_SPEC", "CPU", "nope", "MAINBOARD", "socket"),
                matchRule("SAME_CATEGORY", "CPU", "socket", "CPU", "socket"),
                matchRule("TEXT_AT_LEAST", "CPU", "socket", "MAINBOARD", "socket").replace("\"MATCH\"", "\"AT_LEAST\""),
                matchRule("ERROR_SEVERITY", "CPU", "socket", "MAINBOARD", "socket").replace("\"WARNING\"", "\"ERROR\""),
                "{\"name\":\"NO_SIDES\",\"severity\":\"WARNING\",\"type\":\"MATCH\",\"label\":\"x\"}",
                """
                {"name":"BAD_MARGIN","severity":"WARNING","type":"POWER_BUDGET","label":"x",
                 "consumers":[{"category":"CPU","spec":"tdpW"}],"supply":{"category":"PSU","spec":"wattage"},"margin":5}""",
                matchRule("lowercase", "CPU", "socket", "MAINBOARD", "socket"),
        };
        for (String body : invalid) {
            mvc.perform(post(URL).header("Authorization", staff).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(patch(URL + "/" + UUID.randomUUID() + "/status").header("Authorization", staff)
                .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}")).andExpect(status().isNotFound());
    }

    @Test
    void runsDraftAndSavedRulesAgainstTestCases() throws Exception {
        UUID am5Cpu = product("CPU-AMD-7600"), am5Board = product("MB-GIGA-B650M"), intelBoard = product("MB-MSI-Z790-D5");
        String draft = matchRule("DRAFT_SOCKET", "CPU", "socket", "MAINBOARD", "socket");
        String request = """
                {"rule":%s,"cases":[
                  {"productIds":["%s","%s"],"expected":"PASS"},
                  {"productIds":["%s","%s"],"expected":"WARNING"},
                  {"productIds":["%s"],"expected":"PASS"}]}
                """.formatted(draft, am5Cpu, am5Board, am5Cpu, intelBoard, am5Cpu);

        String body = mvc.perform(post(URL + "/tests").header("Authorization", staff)
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allPassed").value(false))
                .andReturn().getResponse().getContentAsString();
        JsonNode cases = json.readTree(body).get("cases");
        assertEquals("PASS", cases.get(0).get("status").asText());
        assertTrue(cases.get(0).get("passed").asBoolean());
        assertEquals("WARNING", cases.get(1).get("status").asText());
        assertTrue(cases.get(1).get("passed").asBoolean());
        assertEquals("NOT_APPLICABLE", cases.get(2).get("status").asText());
        assertFalse(cases.get(2).get("passed").asBoolean());
        assertEquals(0, jdbc.queryForObject("select count(*) from compatibility_rules where name = 'DRAFT_SOCKET'", Integer.class));

        // Rule đã lưu: PSU_POWER_BUDGET với i9 14900K + RTX 4090: (125 + 450 + 100) × 1.2 = 810 > 750.
        UUID ruleId = jdbc.queryForObject("select id from compatibility_rules where name = 'PSU_POWER_BUDGET'", UUID.class);
        mvc.perform(post(URL + "/tests").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ruleId":"%s","cases":[{"productIds":["%s","%s","%s"],"expected":"WARNING"},
                                                        {"productIds":["%s","%s","%s"],"expected":"PASS"}]}
                                """.formatted(ruleId, product("CPU-INT-14900K"), product("GPU-MSI-4090"), product("PSU-MSI-750-GLD"),
                                product("CPU-INT-14900K"), product("GPU-MSI-4090"), product("PSU-CORS-1000-GLD"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.allPassed").value(true))
                .andExpect(jsonPath("$.cases[0].message").value(org.hamcrest.Matchers.containsString("810W")));

        mvc.perform(post(URL + "/tests").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"cases\":[{\"productIds\":[\"%s\"]}]}".formatted(am5Cpu)))
                .andExpect(status().isBadRequest());
        mvc.perform(post(URL + "/tests").header("Authorization", staff).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ruleId\":\"%s\",\"cases\":[{\"productIds\":[\"%s\"]}]}".formatted(ruleId, UUID.randomUUID())))
                .andExpect(status().isBadRequest());
    }
}
