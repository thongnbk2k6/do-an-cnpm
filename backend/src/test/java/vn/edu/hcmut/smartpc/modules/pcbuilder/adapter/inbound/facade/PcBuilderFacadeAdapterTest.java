package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.inbound.facade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.fixedClock;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildDemandDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.BuildLineItemDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.CartCompatibilityResultDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.IssueDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.api.dto.ValidatedBuildDto;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.BuildView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.BuildDemandPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.BuildEvaluationService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.BuildManagementService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.CartCompatibilityService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service.ComponentDemandService;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCompletenessEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildValidityEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.BlockingCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.CleanCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.DirectUnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.FakeCatalog;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.InMemoryPCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.SequentialIds;

class PcBuilderFacadeAdapterTest {

    private static final UUID OWNER = id(9001);
    private static final Instant FROM = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-11-05T00:00:00Z");

    private final InMemoryPCBuildRepository repository = new InMemoryPCBuildRepository();
    private final FakeCatalog products = new FakeCatalog(catalog());

    private BuildEvaluationService evaluation(CheckCompatibilityUseCase compatibility) {
        return new BuildEvaluationService(products, compatibility, new BuildCompletenessEvaluator(),
                new BuildValidityEvaluator());
    }

    private BuildManagementService manage(CheckCompatibilityUseCase compatibility) {
        return new BuildManagementService(repository, products, evaluation(compatibility), new DirectUnitOfWork(),
                fixedClock(), new SequentialIds());
    }

    private PcBuilderFacadeAdapter facade(CheckCompatibilityUseCase compatibility) {
        return new PcBuilderFacadeAdapter(manage(compatibility), evaluation(compatibility),
                new CartCompatibilityService(products, compatibility),
                new ComponentDemandService((from, to, limit) -> List.of(
                        new BuildDemandPort.DemandRow(id(1), ProductCategory.CPU, 3L))));
    }

    private static List<BuildLine> sixPartLines() {
        return List.of(new BuildLine(id(1), 1), new BuildLine(id(2), 1), new BuildLine(id(3), 2),
                new BuildLine(id(6), 1), new BuildLine(id(7), 1), new BuildLine(id(8), 1));
    }

    private static boolean hasIssue(ValidatedBuildDto dto, String kind, String severity, String code) {
        return dto.issues().stream().anyMatch(issue -> issue.kind().equals(kind)
                && issue.severity().equals(severity) && issue.code().equals(code));
    }

    @Test
    void validateBuildForPurchaseMapsValidBuildToDto() {
        BuildView created = manage(new CleanCompatibility())
                .create(OWNER, new BuildCommands.CreateBuild("Đủ bộ", null, sixPartLines()));

        ValidatedBuildDto dto = facade(new CleanCompatibility()).validateBuildForPurchase(OWNER, created.id());

        assertEquals(created.id(), dto.buildId());
        assertTrue(dto.complete());
        assertTrue(dto.valid());
        assertTrue(dto.fullyVerified());
        assertEquals(18_500_000L, dto.totalPriceVnd());
        assertEquals(6, dto.lines().size());
        assertTrue(dto.issues().isEmpty());
    }

    @Test
    void validateBuildForPurchaseThrowsWhenBuildIsNotValid() {
        BuildView created = manage(new CleanCompatibility()).create(OWNER,
                new BuildCommands.CreateBuild("Thiếu nguồn", null, List.of(
                        new BuildLine(id(1), 1), new BuildLine(id(2), 1), new BuildLine(id(3), 2),
                        new BuildLine(id(6), 1), new BuildLine(id(8), 1))));

        DomainException ex = assertThrows(DomainException.class,
                () -> facade(new CleanCompatibility()).validateBuildForPurchase(OWNER, created.id()));

        assertEquals(BuildErrorCode.BUILD_NOT_PURCHASABLE, ex.code());
    }

    @Test
    void candidateIssuesAreMappedToStableKindSeverityAndCode() {
        ValidatedBuildDto dto = facade(new BlockingCompatibility(Set.of(id(7)))).evaluateCandidateBuild(
                List.of(new BuildLineItemDto(id(1), 1), new BuildLineItemDto(id(2), 1),
                        new BuildLineItemDto(id(3), 1), new BuildLineItemDto(id(4), 1),
                        new BuildLineItemDto(id(6), 1), new BuildLineItemDto(id(7), 1)),
                null);

        assertFalse(dto.valid());
        assertNull(dto.buildId());
        assertNull(dto.budgetDifferenceVnd());
        assertTrue(hasIssue(dto, "RULE_VIOLATION", "BLOCKING", "TEST_BLOCK"));
        assertTrue(hasIssue(dto, "MISSING_CATEGORY", "BLOCKING", "CASE"));
        assertTrue(hasIssue(dto, "AVAILABILITY", "WARNING", "OUT_OF_STOCK"));
    }

    @Test
    void cartCompatibilityIsMappedToDto() {
        CartCompatibilityResultDto result = facade(new BlockingCompatibility(Set.of(id(7))))
                .validateCartItemsCompatibility(List.of(
                        new BuildLineItemDto(id(1), 1), new BuildLineItemDto(id(7), 1)));

        assertFalse(result.compatible());
        assertEquals(1, result.issues().size());
        IssueDto issue = result.issues().get(0);
        assertEquals("RULE_VIOLATION", issue.kind());
        assertEquals("BLOCKING", issue.severity());
        assertEquals("TEST_BLOCK", issue.code());
        assertEquals(List.of(id(7)), issue.productIds());
    }

    @Test
    void demandRowsAreMappedToPublicDto() {
        List<BuildDemandDto> rows = facade(new CleanCompatibility()).getTopSelectedComponents(FROM, TO, 5);

        assertEquals(List.of(new BuildDemandDto(id(1), ProductCategory.CPU, 3L)), rows);
    }
}
