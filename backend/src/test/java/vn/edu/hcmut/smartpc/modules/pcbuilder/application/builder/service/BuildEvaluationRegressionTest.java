package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.BuilderRegressionFixtures.*;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.product;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCompletenessEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildValidityEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.FindingKind;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.FakeCatalog;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.InMemoryPCBuildRepository;

class BuildEvaluationRegressionTest {
    private BuildEvaluationService evaluation(List<ProductView> products) {
        return new BuildEvaluationService(new FakeCatalog(products), realCompatibility(),
                new BuildCompletenessEvaluator(), new BuildValidityEvaluator());
    }

    private AlternativeSuggestionService alternatives(List<ProductView> products) {
        FakeCatalog catalog = new FakeCatalog(products);
        return new AlternativeSuggestionService(new InMemoryPCBuildRepository(),
                catalog, new BuildEvaluationService(catalog, realCompatibility(),
                new BuildCompletenessEvaluator(), new BuildValidityEvaluator()));
    }

    @Test
    void cpuWithoutIntegratedGraphicsRequiresDedicatedGpu() {
        var products = completeCatalog();
        products.set(0, withSpec(products.get(0), "integrated_gpu", "false"));
        BuildEvaluationView view = evaluation(products).evaluate(completeLines(), null);
        assertFalse(view.complete());
        assertFalse(view.valid());
        assertFalse(view.fullyVerified());
        assertTrue(view.missingCategories().contains(ProductCategory.GPU));
        assertTrue(view.completenessIssues().stream().anyMatch(issue -> issue.code().equals("GPU")
                && issue.severity() == Severity.BLOCKING
                && issue.message().equals("Cấu hình còn thiếu linh kiện bắt buộc: card đồ họa.")
                && issue.suggestedAction().equals("Bổ sung card đồ họa cho cấu hình.")));
    }

    @Test
    void integratedGraphicsSatisfiesDisplayRequirement() {
        var view = evaluation(completeCatalog()).evaluate(completeLines(), null);
        assertTrue(view.complete());
        assertTrue(view.valid());
        assertTrue(view.fullyVerified());
    }

    @Test
    void dedicatedGpuSatisfiesDisplayRequirementWithoutIntegratedGraphics() {
        var products = completeCatalog();
        products.set(0, withSpec(products.get(0), "integrated_gpu", "false"));
        products.add(product(7, ProductCategory.GPU, 500, 10,
                Map.of("gpu_board_power_w", "200", "length_mm", "200")));
        products.set(5, withSpec(products.get(5), "max_gpu_length_mm", "300"));
        var lines = new ArrayList<>(completeLines());
        lines.add(new BuildLine(id(7), 1));
        var view = evaluation(products).evaluate(lines, null);
        assertTrue(view.complete());
        assertTrue(view.valid());
        assertTrue(view.fullyVerified());
    }

    @Test
    void unknownIntegratedGraphicsKeepsExistingWarningPolicy() {
        var products = completeCatalog();
        products.set(0, withSpec(products.get(0), "integrated_gpu", null));
        var view = evaluation(products).evaluate(completeLines(), null);
        assertTrue(view.valid());
        assertFalse(view.fullyVerified());
        assertTrue(view.compatibility().hasMissingData());
    }

    @Test
    void knownRamModuleCountStillBlocksWhenCapacityIsMissing() {
        var products = completeCatalog();
        products.set(2, withSpec(products.get(2), "capacity_gb", null));
        var lines = new ArrayList<>(completeLines());
        lines.set(2, new BuildLine(id(3), 5));
        assertMissingAndBlocking(evaluation(products).evaluate(lines, null), "MEMORY_CAPACITY");
    }

    @Test
    void knownRamCapacityStillBlocksWhenModuleCountIsMissing() {
        var products = completeCatalog();
        products.set(2, withSpec(withSpec(products.get(2), "modules", null), "capacity_gb", "128"));
        assertMissingAndBlocking(evaluation(products).evaluate(completeLines(), null), "MEMORY_CAPACITY");
    }

    @Test
    void missingRamCapacityDoesNotBlockWhenKnownModuleCountFits() {
        var products = completeCatalog();
        products.set(2, withSpec(products.get(2), "capacity_gb", null));
        var view = evaluation(products).evaluate(completeLines(), null);
        assertTrue(view.valid());
        assertFalse(view.fullyVerified());
    }

    @Test
    void knownNvmeCountStillBlocksWhenAnotherDriveHasUnknownForm() {
        var products = completeCatalog();
        products.add(product(8, ProductCategory.STORAGE, 100, 10, Map.of()));
        var lines = new ArrayList<>(completeLines());
        lines.set(3, new BuildLine(id(4), 3));
        lines.add(new BuildLine(id(8), 1));
        assertMissingAndBlocking(evaluation(products).evaluate(lines, null), "STORAGE_INTERFACE");
    }

    @Test
    void knownSataCountStillBlocksWhenAnotherDriveHasUnknownInterface() {
        var products = completeCatalog();
        products.set(3, product(4, ProductCategory.STORAGE, 200, 10,
                Map.of("form_factor", "2_5", "interface", "SATA")));
        products.add(product(8, ProductCategory.STORAGE, 100, 10, Map.of("form_factor", "M2")));
        var lines = new ArrayList<>(completeLines());
        lines.set(3, new BuildLine(id(4), 3));
        lines.add(new BuildLine(id(8), 1));
        assertMissingAndBlocking(evaluation(products).evaluate(lines, null), "STORAGE_INTERFACE");
    }

    @Test
    void knownM2InterfaceStillConsumesSlotsWhenProtocolIsMissing() {
        var products = completeCatalog();
        products.set(3, withSpec(products.get(3), "protocol", null));
        var lines = new ArrayList<>(completeLines());
        lines.set(3, new BuildLine(id(4), 3));
        assertMissingAndBlocking(evaluation(products).evaluate(lines, null), "STORAGE_INTERFACE");
    }

    @Test
    void missingDriveDataBelowKnownSlotLimitRemainsAWarning() {
        var products = completeCatalog();
        products.add(product(8, ProductCategory.STORAGE, 100, 10, Map.of()));
        var lines = new ArrayList<>(completeLines());
        lines.add(new BuildLine(id(8), 1));
        var view = evaluation(products).evaluate(lines, null);
        assertTrue(view.valid());
        assertFalse(view.fullyVerified());
    }

    @Test
    void cartRejectsMultipleCpusRegardlessOfOrder() {
        var products = completeCatalog();
        products.add(product(7, ProductCategory.CPU, 300, 10, Map.of("socket", "AM4")));
        var service = new CartCompatibilityService(new FakeCatalog(products), realCompatibility());
        for (var lines : List.of(List.of(new BuildLine(id(1), 1), new BuildLine(id(7), 1)),
                List.of(new BuildLine(id(7), 1), new BuildLine(id(1), 1)))) {
            var failure = assertThrows(DomainException.class, () -> service.check(lines));
            assertEquals(BuildErrorCode.BUILD_COMPOSITION_INVALID, failure.code());
        }
    }

    @Test
    void cartRejectsCpuQuantityAboveOne() {
        var service = new CartCompatibilityService(new FakeCatalog(completeCatalog()), realCompatibility());
        var failure = assertThrows(DomainException.class,
                () -> service.check(List.of(new BuildLine(id(1), 2))));
        assertEquals(BuildErrorCode.BUILD_COMPOSITION_INVALID, failure.code());
    }

    @Test
    void partialBuildCanHaveCompatibleCpuAlternatives() {
        var products = completeCatalog();
        products.add(product(7, ProductCategory.CPU, 300, 10, products.get(0).specs()));
        var views = alternatives(products).forCandidateBuild(List.of(new BuildLine(id(1), 1)), id(1), null, 5);
        assertEquals(List.of(id(7)), views.stream().map(view -> view.product().id()).toList());
        assertFalse(views.get(0).evaluation().complete());
        assertFalse(views.get(0).evaluation().valid());
    }

    @Test
    void resultLimitDoesNotChangeTheCandidateSearchPool() {
        var products = completeCatalog();
        for (int n = 100; n < 105; n++) {
            products.add(product(n, ProductCategory.MEMORY, n, 10,
                    Map.of("memory_type", "DDR4", "modules", "1", "capacity_gb", "16")));
        }
        products.add(product(105, ProductCategory.MEMORY, 105, 10, products.get(2).specs()));
        var service = alternatives(products);
        var one = service.forCandidateBuild(completeLines(), id(3), null, 1);
        var five = service.forCandidateBuild(completeLines(), id(3), null, 5);
        assertEquals(List.of(id(105)), one.stream().map(view -> view.product().id()).toList());
        assertEquals(five.subList(0, 1), one);
    }

    @Test
    void searchEvaluatesAtMost100CandidatesUsingTwoCatalogBatches() {
        var products = completeCatalog();
        for (int n = 100; n < 201; n++) {
            products.add(product(n, ProductCategory.MEMORY, n, 10, products.get(2).specs()));
        }
        FakeCatalog catalog = new FakeCatalog(products);
        var checks = new java.util.concurrent.atomic.AtomicInteger();
        var engine = realCompatibility();
        var evaluator = new BuildEvaluationService(catalog, snapshot -> {
            checks.incrementAndGet();
            return engine.check(snapshot);
        }, new BuildCompletenessEvaluator(), new BuildValidityEvaluator());
        var service = new AlternativeSuggestionService(new InMemoryPCBuildRepository(), catalog, evaluator);
        var views = service.forCandidateBuild(completeLines(), id(3), null, 20);
        assertEquals(20, views.size());
        assertEquals(100, checks.get());
        assertEquals(2, catalog.calls());
    }

    @Test
    void candidateMissingCriticalPowerDataIsExcluded() {
        var products = completeCatalog();
        products.add(withSpec(product(7, ProductCategory.CPU, 300, 10, products.get(0).specs()),
                "cpu_max_sustained_power_w", null));
        assertTrue(alternatives(products).forCandidateBuild(completeLines(), id(1), null, 5).isEmpty());
    }

    private static void assertMissingAndBlocking(BuildEvaluationView view, String ruleCode) {
        assertFalse(view.valid());
        assertFalse(view.fullyVerified());
        var findings = view.compatibility().findings().stream()
                .filter(finding -> finding.ruleCode().equals(ruleCode)).toList();
        assertTrue(findings.stream().anyMatch(finding -> finding.kind() == FindingKind.MISSING_DATA));
        assertTrue(findings.stream().anyMatch(finding -> finding.kind() == FindingKind.RULE_VIOLATION
                && finding.severity() == Severity.BLOCKING));
    }
}
