package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.fixedClock;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.BuildView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildCompletenessEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.service.BuildValidityEvaluator;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.CleanCompatibility;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.DirectUnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.FakeCatalog;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.InMemoryPCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.SequentialIds;

class PurchaseValidationTest {

    private static final UUID OWNER = id(8001);
    private static final UUID OTHER = id(8002);

    private final FakeCatalog products = new FakeCatalog(catalog());
    private final BuildManagementService service = new BuildManagementService(new InMemoryPCBuildRepository(),
            products, new BuildEvaluationService(products, new CleanCompatibility(), new BuildCompletenessEvaluator(),
            new BuildValidityEvaluator()),
            new DirectUnitOfWork(), fixedClock(), new SequentialIds());

    private static List<BuildLine> sixPartLines() {
        return List.of(new BuildLine(id(1), 1), new BuildLine(id(2), 1), new BuildLine(id(3), 2),
                new BuildLine(id(6), 1), new BuildLine(id(7), 1), new BuildLine(id(8), 1));
    }

    @Test
    void completeBuildIsReturnedForPurchase() {
        BuildView created = service.create(OWNER, new BuildCommands.CreateBuild("Đủ bộ", null, sixPartLines()));

        BuildEvaluationView view = service.validateForPurchase(OWNER, created.id());

        assertTrue(view.valid());
        assertTrue(view.fullyVerified());
        assertEquals(18_500_000L, view.totalPriceVnd());
    }

    @Test
    void buildMissingPsuIsNotPurchasable() {
        BuildView created = service.create(OWNER, new BuildCommands.CreateBuild("Thiếu nguồn", null, List.of(
                new BuildLine(id(1), 1), new BuildLine(id(2), 1), new BuildLine(id(3), 2),
                new BuildLine(id(6), 1), new BuildLine(id(8), 1))));

        DomainException ex = assertThrows(DomainException.class,
                () -> service.validateForPurchase(OWNER, created.id()));

        assertEquals(BuildErrorCode.BUILD_NOT_PURCHASABLE, ex.code());
    }

    @Test
    void otherCustomerGetsBuildNotFoundInsteadOfPurchaseError() {
        BuildView created = service.create(OWNER, new BuildCommands.CreateBuild("Của chủ", null, sixPartLines()));

        DomainException ex = assertThrows(DomainException.class,
                () -> service.validateForPurchase(OTHER, created.id()));

        assertEquals(BuildErrorCode.BUILD_NOT_FOUND, ex.code());
    }
}
