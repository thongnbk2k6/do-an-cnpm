package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.NOW;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.product;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.SuggestAlternativesUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCompletenessEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildValidityEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.BlockingCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.CleanCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.FakeCatalog;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.InMemoryPCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.MissingDataCompatibility;

class AlternativeSuggestionServiceTest {

    private static final UUID OWNER = id(7001);
    private static final UUID OTHER = id(7002);
    private static final UUID BUILD = id(7100);
    private static final long BUDGET = 19_000_000L;
    private static final Map<String, String> SSD_SPECS =
            Map.of("form_factor", "M2", "interface", "PCIe", "protocol", "NVMe");

    private final InMemoryPCBuildRepository repository = new InMemoryPCBuildRepository();

    private static List<ProductView> storageCatalog() {
        List<ProductView> products = new ArrayList<>(catalog());
        products.add(product(13, ProductCategory.STORAGE, 1_000_000L, 10, SSD_SPECS));
        products.add(product(14, ProductCategory.STORAGE, 2_500_000L, 10, SSD_SPECS));
        products.add(product(15, ProductCategory.STORAGE, 1_200_000L, 0, SSD_SPECS));
        products.add(new ProductView(id(16), ProductCategory.STORAGE, "SP 16", 1_300_000L, false, 10, SSD_SPECS));
        products.add(product(17, ProductCategory.STORAGE, 4_000_000L, 10, SSD_SPECS));
        return products;
    }

    private static PCBuild sixPartBuild(UUID owner, Long budget) {
        PCBuild build = PCBuild.create(BUILD, owner, "Máy học tập", budget, NOW);
        build.addItem(id(1), ProductCategory.CPU, 1, NOW);
        build.addItem(id(2), ProductCategory.MOTHERBOARD, 1, NOW);
        build.addItem(id(3), ProductCategory.MEMORY, 2, NOW);
        build.addItem(id(6), ProductCategory.STORAGE, 1, NOW);
        build.addItem(id(7), ProductCategory.PSU, 1, NOW);
        build.addItem(id(8), ProductCategory.CASE, 1, NOW);
        return build;
    }

    private AlternativeSuggestionService service(CheckCompatibilityUseCase compatibility) {
        FakeCatalog products = new FakeCatalog(storageCatalog());
        return new AlternativeSuggestionService(repository, products, new BuildEvaluationService(products, compatibility,
                new BuildCompletenessEvaluator(), new BuildValidityEvaluator()));
    }

    private static List<BuildLine> sixPartLines() {
        return List.of(new BuildLine(id(1), 1), new BuildLine(id(2), 1), new BuildLine(id(3), 2),
                new BuildLine(id(6), 1), new BuildLine(id(7), 1), new BuildLine(id(8), 1));
    }

    private static List<UUID> ids(List<AlternativeEvaluationView> views) {
        return views.stream().map(view -> view.product().id()).toList();
    }

    @Test
    void fittingSubstitutesComeFirstThenSmallestBudgetDifference() {
        repository.save(sixPartBuild(OWNER, BUDGET));

        List<AlternativeEvaluationView> views = service(new CleanCompatibility()).forSavedBuild(OWNER, BUILD, id(6), 10);

        assertEquals(List.of(id(14), id(13), id(17)), ids(views));
        assertEquals(19_000_000L, views.get(0).evaluation().totalPriceVnd());
        assertEquals(0L, views.get(0).evaluation().budgetDifferenceVnd());
        assertTrue(views.get(0).evaluation().fullyVerified());
    }

    @Test
    void substituteWithMissingDataIsKeptAndRankedByPriceWithoutBudget() {
        repository.save(sixPartBuild(OWNER, null));

        List<AlternativeEvaluationView> views = service(new MissingDataCompatibility(Set.of(id(14))))
                .forSavedBuild(OWNER, BUILD, id(6), 10);

        assertEquals(List.of(id(13), id(14), id(17)), ids(views));
        assertFalse(views.get(1).evaluation().fullyVerified());
        assertNull(views.get(2).evaluation().budgetDifferenceVnd());
    }

    @Test
    void substituteThatBreaksCompatibilityIsExcluded() {
        repository.save(sixPartBuild(OWNER, BUDGET));

        List<AlternativeEvaluationView> views = service(new BlockingCompatibility(Set.of(id(14))))
                .forSavedBuild(OWNER, BUILD, id(6), 10);

        assertEquals(List.of(id(13), id(17)), ids(views));
    }

    @Test
    void limitKeepsOnlyTheBestRankedSubstitutes() {
        repository.save(sixPartBuild(OWNER, BUDGET));

        List<AlternativeEvaluationView> views = service(new CleanCompatibility()).forSavedBuild(OWNER, BUILD, id(6), 1);

        assertEquals(List.of(id(14)), ids(views));
    }

    @Test
    void rejectsLimitOutsideAllowedRange() {
        repository.save(sixPartBuild(OWNER, BUDGET));
        AlternativeSuggestionService service = service(new CleanCompatibility());

        DomainException low = assertThrows(DomainException.class,
                () -> service.forSavedBuild(OWNER, BUILD, id(6), 0));
        assertEquals(BuildErrorCode.BUILD_COMPOSITION_INVALID, low.code());
        DomainException high = assertThrows(DomainException.class,
                () -> service.forSavedBuild(OWNER, BUILD, id(6), SuggestAlternativesUseCase.MAX_LIMIT + 1));
        assertEquals(BuildErrorCode.BUILD_COMPOSITION_INVALID, high.code());
    }

    @Test
    void otherCustomerGetsBuildNotFoundAndUnknownItemIsReported() {
        repository.save(sixPartBuild(OWNER, BUDGET));
        AlternativeSuggestionService service = service(new CleanCompatibility());

        DomainException notOwned = assertThrows(DomainException.class,
                () -> service.forSavedBuild(OTHER, BUILD, id(6), 10));
        assertEquals(BuildErrorCode.BUILD_NOT_FOUND, notOwned.code());

        DomainException noItem = assertThrows(DomainException.class,
                () -> service.forSavedBuild(OWNER, BUILD, id(12), 10));
        assertEquals(BuildErrorCode.BUILD_ITEM_NOT_FOUND, noItem.code());
    }

    @Test
    void candidateBuildRanksTheSameWayAndIsNotSaved() {
        List<AlternativeEvaluationView> views = service(new CleanCompatibility())
                .forCandidateBuild(sixPartLines(), id(6), BUDGET, 10);

        assertEquals(List.of(id(14), id(13), id(17)), ids(views));
        assertTrue(repository.findPageByCustomerId(OWNER, new PageSpec(0, 10)).content().isEmpty());
    }

    @Test
    void candidateReplacementMustBeOneOfTheLines() {
        AlternativeSuggestionService service = service(new CleanCompatibility());

        DomainException ex = assertThrows(DomainException.class, () -> service.forCandidateBuild(
                List.of(new BuildLine(id(1), 1)), id(6), null, 10));

        assertEquals(BuildErrorCode.BUILD_ITEM_NOT_IN_REQUEST, ex.code());
    }
}
