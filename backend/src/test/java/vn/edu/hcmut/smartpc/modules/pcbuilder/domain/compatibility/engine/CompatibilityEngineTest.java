package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Finding;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.PowerSummary;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.SpecValues;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ActiveRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.CpuMotherboardSocketRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.PsuWattageRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.StandardRules;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompatibilityEngineTest {

    private static final CompatibilityEngine ENGINE = new CompatibilityEngine();
    private static final RuleSet ALL_RULES = ruleSet(StandardRules.all());

    private static final UUID CPU_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID MB_ID = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID RAM_ID = UUID.fromString("00000000-0000-4000-8000-000000000003");
    private static final UUID GPU_ID = UUID.fromString("00000000-0000-4000-8000-000000000004");
    private static final UUID PSU_ID = UUID.fromString("00000000-0000-4000-8000-000000000005");
    private static final UUID CASE_ID = UUID.fromString("00000000-0000-4000-8000-000000000006");
    private static final UUID COOLER_ID = UUID.fromString("00000000-0000-4000-8000-000000000007");
    private static final UUID M2_ID = UUID.fromString("00000000-0000-4000-8000-000000000008");
    private static final UUID SATA_ID = UUID.fromString("00000000-0000-4000-8000-000000000009");

    /**
     * Cấu hình vượt qua mọi rule chuẩn. Các test có thể thay socket CPU và công suất PSU.
     */
    private static BuildSnapshot build(String cpuSocket, String wattage) {
        return new BuildSnapshot(List.of(
                view(CPU_ID, ProductCategory.CPU, "CPU A", 1, Map.of(
                        "socket", cpuSocket,
                        "cpu_max_sustained_power_w", "170",
                        "tdp_w", "125",
                        "integrated_gpu", "false")),
                view(MB_ID, ProductCategory.MOTHERBOARD, "MB A", 1, Map.of(
                        "socket", "AM5",
                        "memory_type", "DDR5",
                        "form_factor", "MATX",
                        "memory_slots", "4",
                        "max_memory_gb", "128",
                        "nvme_m2_slots", "2",
                        "sata_ports", "4")),
                view(RAM_ID, ProductCategory.MEMORY, "RAM A", 2, Map.of(
                        "memory_type", "DDR5",
                        "modules", "2",
                        "capacity_gb", "16")),
                view(GPU_ID, ProductCategory.GPU, "GPU A", 1, Map.of(
                        "length_mm", "300",
                        "gpu_board_power_w", "320")),
                view(PSU_ID, ProductCategory.PSU, "PSU A", 1, Map.of(
                        "wattage_w", wattage,
                        "form_factor", "ATX")),
                view(CASE_ID, ProductCategory.CASE, "Case A", 1, Map.of(
                        "max_motherboard_form_factor", "ATX",
                        "max_gpu_length_mm", "330",
                        "max_cooler_height_mm", "170",
                        "psu_form_factor", "ATX")),
                view(COOLER_ID, ProductCategory.COOLER, "Tản A", 1, Map.of(
                        "supported_sockets", "AM5, LGA1700",
                        "height_mm", "158",
                        "max_tdp_w", "180")),
                view(M2_ID, ProductCategory.STORAGE, "SSD A", 1, Map.of(
                        "form_factor", "M2",
                        "interface", "PCIE",
                        "protocol", "NVME")),
                view(SATA_ID, ProductCategory.STORAGE, "HDD A", 2, Map.of(
                        "form_factor", "2_5",
                        "interface", "SATA"))));
    }

    private static BuildSnapshot validBuild() {
        return build("AM5", "850");
    }

    private static BuildSnapshot without(BuildSnapshot build, ProductCategory category) {
        return new BuildSnapshot(build.components().stream()
                .filter(c -> c.category() != category)
                .toList());
    }

    private static ComponentView view(UUID id, ProductCategory category, String name, int quantity,
                                      Map<String, String> specs) {
        return new ComponentView(id, category, name, quantity, SpecValues.of(specs));
    }

    private static RuleSet ruleSet(List<CompatibilityRule> rules) {
        List<ActiveRule> active = rules.stream().map(CompatibilityEngineTest::activeRule).toList();
        return RuleSet.of(active, 1L);
    }

    private static ActiveRule activeRule(CompatibilityRule rule) {
        RuleTypeDescriptor d = rule.descriptor();
        RuleConfig config = RuleConfig.create(UUID.randomUUID(), d, d.defaultSeverity(), true, Map.of(),
                d.defaultMessageTemplate(), d.defaultSuggestedAction(), Instant.EPOCH);
        return new ActiveRule(rule, config);
    }

    private static Finding findingFor(CompatibilityReport report, String ruleCode) {
        return report.findings().stream()
                .filter(f -> f.ruleCode().equals(ruleCode))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no finding for " + ruleCode + " in " + report.findings()));
    }

    /** Rule phát sinh ngoại lệ khi đánh giá để xác nhận engine cô lập và báo cáo lỗi. */
    private static final class BrokenRule implements CompatibilityRule {

        private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
                "BROKEN_RULE", "Quy tắc lỗi giả lập", "Dùng để kiểm thử cô lập lỗi.",
                Severity.BLOCKING, false, Set.of(), List.of(),
                "Không dùng trong sản phẩm.", "Không dùng trong sản phẩm.");

        @Override
        public RuleTypeDescriptor descriptor() {
            return DESCRIPTOR;
        }

        @Override
        public Set<String> usedSpecKeys() {
            return Set.of();
        }

        @Override
        public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
            throw new IllegalStateException("lỗi giả lập");
        }
    }

    @Test
    void validBuildHasNoFindingsAndIsFullyVerified() {
        CompatibilityReport report = ENGINE.evaluate(validBuild(), ALL_RULES);

        assertTrue(report.findings().isEmpty(), () -> "unexpected findings: " + report.findings());
        assertTrue(report.fullyVerified());
        assertEquals(Long.valueOf(540L), report.power().sustainedLoadW());
        assertEquals(Long.valueOf(621L), report.power().requiredPsuW());
        assertEquals(Long.valueOf(850L), report.power().psuW());
    }

    @Test
    void blockingViolationsAreOrderedByRuleCode() {
        RuleSet rules = ruleSet(List.of(new PsuWattageRule(), new CpuMotherboardSocketRule()));
        CompatibilityReport report = ENGINE.evaluate(build("LGA1700", "600"), rules);

        List<String> codes = report.findings().stream().map(f -> f.ruleCode()).toList();
        assertEquals(List.of("CPU_MOTHERBOARD_SOCKET", "PSU_WATTAGE"), codes);
        assertTrue(report.hasBlocking());
        assertTrue(report.fullyVerified(), "a violation is a verified result, not missing data");
    }

    @Test
    void violationMessageIsRenderedFromTemplate() {
        CompatibilityReport report = ENGINE.evaluate(build("LGA1700", "850"), ALL_RULES);

        assertEquals("Socket LGA1700 của CPU không khớp với socket AM5 của bo mạch chủ.",
                findingFor(report, "CPU_MOTHERBOARD_SOCKET").message());
    }

    @Test
    void ruleFailureIsIsolatedFromOtherRulesAndFailsClosed() {
        RuleSet set = ruleSet(List.of(new BrokenRule(), new CpuMotherboardSocketRule()));

        CompatibilityReport report = ENGINE.evaluate(build("LGA1700", "850"), set);

        assertTrue(report.hasRuleFailure());
        assertFalse(report.fullyVerified());
        assertEquals(FindingKind.RULE_FAILURE, findingFor(report, "BROKEN_RULE").kind());
        assertEquals(FindingKind.RULE_VIOLATION, findingFor(report, "CPU_MOTHERBOARD_SOCKET").kind());
    }

    @Test
    void missingDataIsNotReportedAsVerified() {
        CompatibilityReport report = ENGINE.evaluate(build("", "850"), ALL_RULES);

        assertTrue(report.hasMissingCriticalData());
        assertFalse(report.fullyVerified());
        Finding f = findingFor(report, "CPU_MOTHERBOARD_SOCKET");
        assertEquals(FindingKind.MISSING_CRITICAL_DATA, f.kind());
        assertEquals(Severity.BLOCKING, f.severity());
        assertEquals("Thông số socket của sản phẩm CPU A đang thiếu hoặc không đọc được nên chưa thể xác nhận tính tương thích.",
                f.message());
        assertEquals("Bổ sung thông số socket cho sản phẩm trong danh mục.", f.suggestedAction());
    }

    @Test
    void powerSummaryIsNullWithoutCpu() {
        PowerSummary power = ENGINE.evaluate(without(validBuild(), ProductCategory.CPU), ALL_RULES).power();

        assertNull(power.sustainedLoadW());
        assertNull(power.requiredPsuW());
        assertEquals(Long.valueOf(850L), power.psuW());
    }

    @Test
    void powerSummaryTreatsAbsentGpuAsZeroLoad() {
        PowerSummary power = ENGINE.evaluate(without(validBuild(), ProductCategory.GPU), ALL_RULES).power();

        assertEquals(Long.valueOf(220L), power.sustainedLoadW()); // Tải nền 50 + CPU 170 + GPU 0.
        assertEquals(Long.valueOf(253L), power.requiredPsuW());   // 220 W nhân biên an toàn 15%.
    }

    @Test
    void sameInputGivesSameReport() {
        BuildSnapshot build = build("LGA1700", "600");

        assertEquals(ENGINE.evaluate(build, ALL_RULES), ENGINE.evaluate(build, ALL_RULES));
    }
}
