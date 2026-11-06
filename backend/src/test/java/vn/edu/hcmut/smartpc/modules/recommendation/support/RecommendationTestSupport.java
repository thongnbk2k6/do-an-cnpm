package vn.edu.hcmut.smartpc.modules.recommendation.support;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.AiRecommenderPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.BuildEvaluationPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.CandidatePoolPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.RecommendationRequestRepository;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiProposal;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildEvaluation;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildIssue;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.PoolProduct;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationErrorCode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.ProductCategory;

public final class RecommendationTestSupport {

    public static final Instant NOW = Instant.parse("2026-11-06T00:00:00Z");

    private RecommendationTestSupport() {
    }

    public static Clock fixedClock() {
        return Clock.fixed(NOW, ZoneOffset.UTC);
    }

    public static UUID id(int n) {
        return new UUID(0L, n);
    }

    public static PoolProduct product(int n, ProductCategory category, long price, int stock, boolean active) {
        return new PoolProduct(id(n), category, category.name() + "-" + n, price, active, stock, Map.of("socket", "AM5"));
    }

    public static Constraints budget(long vnd) {
        return new Constraints(vnd, null, null, List.of(), List.of());
    }

    public static List<PoolProduct> catalog() {
        return List.of(
                product(101, ProductCategory.CPU, 6_000_000L, 5, true),
                product(201, ProductCategory.MOTHERBOARD, 2_000_000L, 5, true),
                product(301, ProductCategory.MEMORY, 1_000_000L, 5, true),
                product(401, ProductCategory.STORAGE, 1_000_000L, 5, true),
                product(501, ProductCategory.PSU, 1_000_000L, 5, true),
                product(601, ProductCategory.CASE, 800_000L, 5, true),
                product(701, ProductCategory.COOLER, 500_000L, 5, true),
                product(801, ProductCategory.GPU, 12_000_000L, 5, true),
                product(901, ProductCategory.CPU, 5_000_000L, 5, false),
                product(902, ProductCategory.CPU, 4_000_000L, 0, true),
                product(903, ProductCategory.ACCESSORY, 100_000L, 5, true));
    }

    public static List<CandidateLine> completeLines() {
        return List.of(
                new CandidateLine(ProductCategory.CPU, id(101), 1),
                new CandidateLine(ProductCategory.MOTHERBOARD, id(201), 1),
                new CandidateLine(ProductCategory.MEMORY, id(301), 1),
                new CandidateLine(ProductCategory.STORAGE, id(401), 1),
                new CandidateLine(ProductCategory.PSU, id(501), 1),
                new CandidateLine(ProductCategory.CASE, id(601), 1),
                new CandidateLine(ProductCategory.COOLER, id(701), 1),
                new CandidateLine(ProductCategory.GPU, id(801), 1));
    }

    public static AiProposal.Candidate candidate(String explanation, List<CandidateLine> lines) {
        return new AiProposal.Candidate(explanation, lines);
    }

    public static final class FakeRepository implements RecommendationRequestRepository {

        private final Map<UUID, RecommendationRequest> rows = new LinkedHashMap<>();

        @Override
        public Optional<RecommendationRequest> findById(UUID id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public RecommendationRequest insert(RecommendationRequest request) {
            if (rows.containsKey(request.id())) {
                throw conflict();
            }
            rows.put(request.id(), request);
            return request;
        }

        @Override
        public RecommendationRequest save(RecommendationRequest request) {
            RecommendationRequest current = rows.get(request.id());
            if (current == null || current.version() != request.version()) {
                throw conflict();
            }
            RecommendationRequest stored = withVersion(request, request.version() + 1);
            rows.put(stored.id(), stored);
            return stored;
        }

        public void externalWrite(UUID id) {
            RecommendationRequest current = rows.get(id);
            rows.put(id, withVersion(current, current.version() + 1));
        }

        public RecommendationRequest get(UUID id) {
            return rows.get(id);
        }

        private static RecommendationRequest withVersion(RecommendationRequest r, long version) {
            return new RecommendationRequest(r.id(), r.customerId(), r.guestTokenHash(), r.prompt(), r.constraints(), r.status(),
                    r.result(), version, r.createdAt(), r.updatedAt());
        }

        private static DomainException conflict() {
            return new DomainException(RecommendationErrorCode.CONCURRENT_UPDATE, "Version conflict", Map.of());
        }
    }

    public static final class FakeUnitOfWork implements UnitOfWork {

        private int depth;

        public int depth() {
            return depth;
        }

        @Override
        public <T> T execute(Supplier<T> action) {
            depth++;
            try {
                return action.get();
            } finally {
                depth--;
            }
        }

        @Override
        public void execute(Runnable action) {
            execute(() -> {
                action.run();
                return null;
            });
        }

        @Override
        public void afterCommit(Runnable action) {
            action.run();
        }
    }

    public static final class FakeAi implements AiRecommenderPort {

        public final List<Integer> depthAtCall = new ArrayList<>();
        public RuntimeException extractError;
        public Constraints extracted = budget(30_000_000L);
        public RuntimeException recommendError;
        public AiProposal proposal;
        public Constraints lastConstraints;
        public Runnable beforeRecommend = () -> {
        };
        public FakeUnitOfWork uow;

        @Override
        public Constraints extractConstraints(String prompt) {
            depthAtCall.add(uow.depth());
            if (extractError != null) {
                throw extractError;
            }
            return extracted;
        }

        @Override
        public AiProposal recommend(Constraints constraints, CandidatePool pool) {
            depthAtCall.add(uow.depth());
            lastConstraints = constraints;
            beforeRecommend.run();
            if (recommendError != null) {
                throw recommendError;
            }
            return proposal;
        }
    }

    public static final class FakeCatalog implements CandidatePoolPort {

        public List<PoolProduct> products = catalog();

        @Override
        public List<PoolProduct> loadProducts(long budgetVnd) {
            return products;
        }
    }

    public static final class FakeEvaluation implements BuildEvaluationPort {

        public final Set<UUID> blocked = new HashSet<>();
        public final Set<UUID> unavailable = new HashSet<>();
        public final Map<UUID, Long> prices = new LinkedHashMap<>();
        public int calls;

        @Override
        public BuildEvaluation evaluate(List<CandidateLine> lines, long budgetVnd) {
            calls++;
            List<BuildIssue> issues = new ArrayList<>();
            long total = 0;
            for (CandidateLine line : lines) {
                total += prices.getOrDefault(line.productId(), 1_000_000L) * line.quantity();
                if (blocked.contains(line.productId())) {
                    issues.add(new BuildIssue("COMPATIBILITY", BuildIssue.BLOCKING, "TEST_BLOCKED",
                            List.of(line.productId()), "Incompatible component", "Choose another component"));
                }
                if (unavailable.contains(line.productId())) {
                    issues.add(new BuildIssue("AVAILABILITY", "WARNING", "OUT_OF_STOCK",
                            List.of(line.productId()), "The product is out of stock", "Choose another product"));
                }
            }
            boolean valid = issues.stream().noneMatch(BuildIssue::blocking);
            return new BuildEvaluation(true, valid, valid, total, budgetVnd - total, issues,
                    lines.stream().map(line -> new vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendedBuild.Item(
                            line.category(), line.productId(), line.category().name(), line.quantity(),
                            prices.getOrDefault(line.productId(), 1_000_000L))).toList());
        }
    }
}
