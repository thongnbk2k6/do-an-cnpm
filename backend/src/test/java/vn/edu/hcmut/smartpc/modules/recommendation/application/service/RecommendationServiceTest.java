package vn.edu.hcmut.smartpc.modules.recommendation.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.budget;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.candidate;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.catalog;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.completeLines;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.fixedClock;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.product;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.ConstraintsCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.Mode;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.RequestRef;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.StartRecommendationCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.GuidedFallbackView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationDetailView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationOutcomeView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.StartRecommendationView;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiProposal;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiUnavailableException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.InvalidAiOutputException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.PoolProduct;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationErrorCode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationStatus;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendedBuild;
import vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.FakeAi;
import vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.FakeCatalog;
import vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.FakeEvaluation;
import vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.FakeRepository;
import vn.edu.hcmut.smartpc.modules.recommendation.support.RecommendationTestSupport.FakeUnitOfWork;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

class RecommendationServiceTest {

    private static final class Harness {
        final FakeRepository repo = new FakeRepository();
        final FakeUnitOfWork uow = new FakeUnitOfWork();
        final FakeAi ai = new FakeAi();
        final FakeCatalog catalog = new FakeCatalog();
        final FakeEvaluation evaluation = new FakeEvaluation();
        final AtomicInteger sequence = new AtomicInteger(1000);
        final RecommendationService service;

        Harness() {
            ai.uow = uow;
            service = new RecommendationService(repo, ai, catalog, evaluation, uow,
                    () -> id(sequence.incrementAndGet()), fixedClock());
        }

        void assertAiCalledOutsideTransaction() {
            assertFalse(ai.depthAtCall.isEmpty());
            for (int depth : ai.depthAtCall) {
                assertEquals(0, depth);
            }
        }
    }

    private static AiProposal validProposal() {
        return new AiProposal(List.of(candidate("Balanced price and performance", completeLines())));
    }

    private static StartRecommendationView guidedStart(Harness h, long vnd) {
        return h.service.start(new StartRecommendationCommand(id(7), Mode.GUIDED, null, budget(vnd)));
    }

    private static List<PoolProduct> catalogWith(PoolProduct... extra) {
        List<PoolProduct> all = new ArrayList<>(catalog());
        for (PoolProduct product : extra) {
            all.add(product);
        }
        return all;
    }

    @Test
    void promptStartsAwaitingConfirmationWithExtractedConstraints() {
        Harness h = new Harness();
        h.ai.extracted = budget(30_000_000L);
        StartRecommendationView view = h.service.start(
                new StartRecommendationCommand(id(7), Mode.PROMPT, "  gaming PC  ", null));
        assertEquals(RecommendationStatus.NEEDS_CONFIRMATION, view.status());
        assertEquals("gaming PC", view.prompt());
        assertEquals(30_000_000L, view.constraints().budgetVnd());
        assertTrue(view.missingCriticalConstraints().isEmpty());
        h.assertAiCalledOutsideTransaction();
    }

    @Test
    void invalidAiOutputOnPromptStartGivesFallback() {
        Harness h = new Harness();
        h.ai.extractError = new InvalidAiOutputException("Invalid schema");
        StartRecommendationView view = h.service.start(
                new StartRecommendationCommand(id(7), Mode.PROMPT, "Gaming PC", null));
        assertEquals(RecommendationStatus.FALLBACK, view.status());
    }

    @Test
    void confirmReturnsCompletedBuildAndCallsAiOutsideTransaction() {
        Harness h = new Harness();
        h.ai.proposal = validProposal();
        StartRecommendationView start = guidedStart(h, 30_000_000L);
        assertTrue(h.ai.depthAtCall.isEmpty());
        RecommendationOutcomeView outcome = h.service.confirm(
                new ConstraintsCommand(start.id(), id(7), budget(30_000_000L)));
        assertEquals(RecommendationStatus.COMPLETED, outcome.status());
        assertEquals(0, outcome.repairIterations());
        assertEquals(1, outcome.builds().size());
        RecommendedBuild build = outcome.builds().get(0);
        assertEquals(8, build.items().size());
        assertTrue(build.evaluation().valid());
        h.assertAiCalledOutsideTransaction();

        RecommendationDetailView detail = h.service.get(new RequestRef(start.id(), id(7)));
        assertEquals(RecommendationStatus.COMPLETED, detail.status());
        assertEquals(1, detail.builds().size());
    }

    @Test
    void productOutsidePoolGivesFallback() {
        Harness h = new Harness();
        h.ai.proposal = new AiProposal(List.of(candidate("x",
                List.of(new CandidateLine(ProductCategory.CPU, id(999), 1)))));
        StartRecommendationView start = guidedStart(h, 30_000_000L);
        assertEquals(RecommendationStatus.FALLBACK,
                h.service.confirm(new ConstraintsCommand(start.id(), id(7), budget(30_000_000L))).status());
        assertEquals(0, h.evaluation.calls);
    }

    @Test
    void threeRepairRoundsWithoutSuccessGiveNoValidBuildWithIssues() {
        Harness h = new Harness();
        h.catalog.products = catalogWith(
                product(102, ProductCategory.CPU, 3_000_000L, 2, true),
                product(103, ProductCategory.CPU, 2_000_000L, 2, true),
                product(104, ProductCategory.CPU, 4_000_000L, 2, true),
                product(105, ProductCategory.CPU, 1_000_000L, 2, true));
        for (int n = 101; n <= 105; n++) {
            h.evaluation.blocked.add(id(n));
        }
        h.ai.proposal = validProposal();
        StartRecommendationView start = guidedStart(h, 30_000_000L);
        RecommendationOutcomeView outcome = h.service.confirm(
                new ConstraintsCommand(start.id(), id(7), budget(30_000_000L)));
        assertEquals(RecommendationStatus.NO_VALID_BUILD, outcome.status());
        assertEquals(3, outcome.repairIterations());
        assertEquals(4, h.evaluation.calls);
        RecommendedBuild build = outcome.builds().get(0);
        assertFalse(build.evaluation().valid());
        assertFalse(build.evaluation().blockingIssues().isEmpty());
    }

    @Test
    void completedRequestCanBeRefinedAndSwitchedToManualEntryWithoutLosingConstraints() {
        Harness h = new Harness();
        h.ai.proposal = validProposal();
        StartRecommendationView start = guidedStart(h, 30_000_000L);
        h.service.confirm(new ConstraintsCommand(start.id(), id(7), budget(30_000_000L)));
        RecommendationOutcomeView refined = h.service.refine(
                new ConstraintsCommand(start.id(), id(7), budget(20_000_000L)));
        assertEquals(RecommendationStatus.COMPLETED, refined.status());
        assertEquals(20_000_000L, refined.constraints().budgetVnd());
        assertEquals(refined.constraints(), h.ai.lastConstraints);
        GuidedFallbackView manual = h.service.fallback(new RequestRef(start.id(), id(7)));
        assertEquals(refined.constraints(), manual.prefill());
        assertNull(h.service.get(new RequestRef(start.id(), id(7))).builds());
        long version = h.repo.get(start.id()).version();
        assertEquals(manual, h.service.fallback(new RequestRef(start.id(), id(7))));
        assertEquals(version, h.repo.get(start.id()).version());
    }

    @Test
    void confirmationCanRetryAfterFallbackWhileRefinementStillRequiresAResult() {
        Harness h = new Harness();
        h.ai.extractError = new AiUnavailableException("timeout");
        StartRecommendationView start = h.service.start(
                new StartRecommendationCommand(id(7), Mode.PROMPT, "Gaming PC", null));
        assertEquals(RecommendationErrorCode.RECOMMENDATION_INVALID_STATE,
                assertThrows(DomainException.class, () -> h.service.refine(
                        new ConstraintsCommand(start.id(), id(7), budget(30_000_000L)))).code());
        h.ai.proposal = validProposal();
        assertEquals(RecommendationStatus.COMPLETED, h.service.confirm(
                new ConstraintsCommand(start.id(), id(7), budget(30_000_000L))).status());
    }

    @Test
    void concurrentChangeDuringAiCallIsConcurrentUpdate() {
        Harness h = new Harness();
        h.ai.proposal = validProposal();
        StartRecommendationView start = guidedStart(h, 30_000_000L);
        UUID requestId = start.id();
        h.ai.beforeRecommend = () -> h.repo.externalWrite(requestId);
        DomainException ex = assertThrows(DomainException.class,
                () -> h.service.confirm(new ConstraintsCommand(requestId, id(7), budget(30_000_000L))));
        assertEquals(RecommendationErrorCode.CONCURRENT_UPDATE, ex.code());
        assertEquals(RecommendationStatus.NEEDS_CONFIRMATION, h.repo.get(requestId).status());
    }

    @Test
    void technicalCompatibilityDoesNotOverrideBudgetOrStockRequirements() {
        for (boolean overBudget : List.of(true, false)) {
            Harness h = new Harness();
            h.ai.proposal = validProposal();
            if (overBudget) {
                h.evaluation.prices.put(id(101), 40_000_000L);
            } else {
                h.evaluation.unavailable.add(id(101));
            }
            StartRecommendationView start = guidedStart(h, 30_000_000L);
            var outcome = h.service.confirm(new ConstraintsCommand(start.id(), id(7), budget(30_000_000L)));
            assertEquals(RecommendationStatus.NO_VALID_BUILD, outcome.status());
            var build = outcome.builds().get(0);
            assertTrue(build.evaluation().valid());
            assertEquals(!overBudget, build.evaluation().withinBudget());
            assertEquals(overBudget, build.evaluation().available());
            long expectedTotal = overBudget ? 47_000_000L : 8_000_000L;
            assertEquals(expectedTotal, build.evaluation().totalPriceVnd());
            assertEquals(expectedTotal, build.items().stream()
                    .mapToLong(item -> item.unitPriceVnd() * item.quantity()).sum());
        }
    }

}
