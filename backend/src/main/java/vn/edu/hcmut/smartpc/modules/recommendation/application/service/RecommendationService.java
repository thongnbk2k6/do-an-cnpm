package vn.edu.hcmut.smartpc.modules.recommendation.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.ConfirmConstraintsUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.GetRecommendationUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.GuidedFallbackUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.ConstraintsCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.Mode;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.RequestRef;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationCommands.StartRecommendationCommand;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.GuidedFallbackView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationDetailView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.RecommendationOutcomeView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RecommendationViews.StartRecommendationView;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.RefineRecommendationUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.in.StartRecommendationUseCase;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.AiRecommenderPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.BuildEvaluationPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.CandidatePoolPort;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.RecommendationRequestRepository;
import vn.edu.hcmut.smartpc.modules.recommendation.application.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiProposal;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.AiUnavailableException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildEvaluation;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateUnavailableException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.Constraints;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.InvalidAiOutputException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationErrorCode;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationRequest;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationResult;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendationStatus;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.RecommendedBuild;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.service.CandidateRepair;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.error.FieldIssue;

public final class RecommendationService implements StartRecommendationUseCase, ConfirmConstraintsUseCase,
        RefineRecommendationUseCase, GuidedFallbackUseCase, GetRecommendationUseCase {

    static final String REPAIR_NOTE = "Hệ thống đã thay thế linh kiện và kiểm tra lại cấu hình sau khi điều chỉnh.";

    private final RecommendationRequestRepository requests;
    private final AiRecommenderPort ai;
    private final CandidatePoolPort candidatePool;
    private final BuildEvaluationPort evaluations;
    private final UnitOfWork unitOfWork;
    private final Supplier<UUID> ids;
    private final Clock clock;

    public RecommendationService(RecommendationRequestRepository requests, AiRecommenderPort ai,
                                 CandidatePoolPort candidatePool, BuildEvaluationPort evaluations,
                                 UnitOfWork unitOfWork, Supplier<UUID> ids, Clock clock) {
        this.requests = Objects.requireNonNull(requests, "requests");
        this.ai = Objects.requireNonNull(ai, "ai");
        this.candidatePool = Objects.requireNonNull(candidatePool, "candidatePool");
        this.evaluations = Objects.requireNonNull(evaluations, "evaluations");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.ids = Objects.requireNonNull(ids, "ids");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public StartRecommendationView start(StartRecommendationCommand command) {
        Objects.requireNonNull(command, "command");
        if (command.mode() == null) {
            throw invalidInput("mode", "Chế độ phải là PROMPT hoặc GUIDED.");
        }
        if (command.mode() == Mode.PROMPT && command.guidedValues() != null
                || command.mode() == Mode.GUIDED && command.prompt() != null) {
            throw invalidInput("mode", "Chỉ cung cấp mô tả nhu cầu hoặc thông tin từ biểu mẫu trong cùng một yêu cầu.");
        }
        if (command.requesterId() == null && command.guestTokenHash() == null) {
            throw invalidInput("owner", "Cần có thông tin xác định khách hàng hoặc khách vãng lai.");
        }
        RecommendationRequest created = command.mode() == Mode.PROMPT
                ? startFromPrompt(command)
                : startGuided(command);
        RecommendationRequest saved = tx(() -> requests.insert(created.withGuestTokenHash(command.requesterId() == null ? command.guestTokenHash() : null)));
        return new StartRecommendationView(saved.id(), saved.status(), saved.prompt(), saved.constraints(),
                saved.missingCriticalConstraints());
    }

    private RecommendationRequest startFromPrompt(StartRecommendationCommand command) {
        String prompt = RecommendationRequest.validatePrompt(command.prompt());
        UUID id = ids.get();
        Instant now = clock.instant();
        try {
            Constraints extracted = ai.extractConstraints(prompt);
            if (extracted == null) {
                throw new InvalidAiOutputException("AI returned null constraints");
            }
            return RecommendationRequest.fromExtracted(id, command.requesterId(), prompt, extracted, now);
        } catch (AiUnavailableException | InvalidAiOutputException ex) {
            return RecommendationRequest.promptFallback(id, command.requesterId(), prompt, now);
        }
    }

    private RecommendationRequest startGuided(StartRecommendationCommand command) {
        if (command.guidedValues() == null) {
            throw invalidInput("guidedValues", "Cần cung cấp thông tin từ biểu mẫu khi sử dụng chế độ GUIDED.");
        }
        return RecommendationRequest.fromGuided(ids.get(), command.requesterId(), command.guidedValues(), clock.instant());
    }

    @Override
    public RecommendationOutcomeView confirm(ConstraintsCommand command) {
        return recommend(command, false);
    }

    @Override
    public RecommendationOutcomeView refine(ConstraintsCommand command) {
        return recommend(command, true);
    }

    private RecommendationOutcomeView recommend(ConstraintsCommand command, boolean refinement) {
        Objects.requireNonNull(command, "command");
        RecommendationRequest current = loadAccessible(command.requestId(), command.requesterId(), command.guestTokenHash());
        current.requireConfirmable(refinement);
        if (command.constraints() == null) {
            throw invalidInput("constraints", "Cần cung cấp các tiêu chí cấu hình.");
        }
        Constraints constraints = command.constraints().requireBudget();
        // Không giữ giao dịch CSDL trong lúc chờ AI; version đã đọc bảo vệ lần ghi sau cùng.
        Pipeline outcome = runPipeline(constraints);
        Instant now = clock.instant();
        RecommendationRequest next = switch (outcome.status()) {
            case COMPLETED, NO_VALID_BUILD -> current.withResult(constraints, outcome.status(),
                    new RecommendationResult(outcome.builds(), outcome.repairIterations()), now);
            default -> current.withFallback(constraints, now);
        };
        RecommendationRequest saved = tx(() -> requests.save(next));
        return toOutcomeView(saved);
    }

    private Pipeline runPipeline(Constraints constraints) {
        long budget = constraints.budgetVnd();
        CandidatePool pool;
        AiProposal proposal;
        try {
            pool = CandidatePool.of(candidatePool.loadProducts(budget), budget);
            if (pool.size() == 0) {
                return Pipeline.noValidBuild(List.of(), 0);
            }
            proposal = ai.recommend(constraints, pool);
            if (proposal == null) {
                throw new InvalidAiOutputException("AI returned a null proposal");
            }
            proposal.validateAgainst(pool);
        } catch (AiUnavailableException | InvalidAiOutputException ex) {
            return Pipeline.fallback();
        }
        List<RecommendedBuild> valid = new ArrayList<>();
        List<RecommendedBuild> invalid = new ArrayList<>();
        int rounds = 0;
        boolean unavailableCandidate = false;
        Set<List<CandidateLine>> seen = new java.util.HashSet<>();
        for (AiProposal.Candidate candidate : proposal.candidates()) {
            Repaired repaired;
            try {
                repaired = repairCandidate(candidate, pool, budget);
            } catch (CandidateUnavailableException ex) {
                unavailableCandidate = true;
                continue;
            }
            rounds = Math.max(rounds, repaired.iterations());
            List<CandidateLine> key = repaired.lines().stream()
                    .sorted(java.util.Comparator.comparing(CandidateLine::productId)).toList();
            if (!seen.add(key)) {
                continue;
            }
            RecommendedBuild build = toBuild(repaired);
            if (repaired.evaluation().recommendable(budget)) {
                valid.add(build);
            } else {
                invalid.add(build);
            }
        }
        if (!valid.isEmpty()) {
            return Pipeline.completed(valid, rounds);
        }
        return unavailableCandidate ? Pipeline.fallback() : Pipeline.noValidBuild(invalid, rounds);
    }

    private Repaired repairCandidate(AiProposal.Candidate candidate, CandidatePool pool, long budget) {
        List<CandidateLine> lines = List.copyOf(candidate.lines());
        Set<UUID> rejected = Set.of();
        BuildEvaluation evaluation = evaluations.evaluate(lines, budget);
        int iterations = 0;
        while (!evaluation.recommendable(budget) && iterations < CandidateRepair.MAX_REPAIR_ITERATIONS) {
            Optional<CandidateRepair.Step> step =
                    CandidateRepair.repair(lines, evaluation.issues(), pool, budget, rejected);
            if (step.isEmpty()) {
                break;
            }
            lines = step.get().lines();
            rejected = step.get().rejected();
            iterations++;
            evaluation = evaluations.evaluate(lines, budget);
        }
        return new Repaired(candidate.explanation(), lines, evaluation, iterations);
    }

    private static RecommendedBuild toBuild(Repaired repaired) {
        List<RecommendedBuild.Item> items = repaired.evaluation().items();
        String explanation = repaired.iterations() == 0
                ? repaired.explanation()
                : REPAIR_NOTE;
        return new RecommendedBuild(explanation, items, repaired.evaluation());
    }

    @Override
    public GuidedFallbackView fallback(RequestRef ref) {
        Objects.requireNonNull(ref, "ref");
        RecommendationRequest current = loadAccessible(ref.requestId(), ref.requesterId(), ref.guestTokenHash());
        RecommendationRequest next = current.asGuidedFallback(clock.instant());
        RecommendationRequest result = next == current ? current : tx(() -> requests.save(next));
        return new GuidedFallbackView(result.id(), result.status(), result.prefill(), result.prompt());
    }

    @Override
    public RecommendationDetailView get(RequestRef ref) {
        Objects.requireNonNull(ref, "ref");
        RecommendationRequest found = loadAccessible(ref.requestId(), ref.requesterId(), ref.guestTokenHash());
        return new RecommendationDetailView(found.id(), found.status(), found.prompt(), found.constraints(),
                found.builds());
    }

    private RecommendationRequest loadAccessible(UUID requestId, UUID requesterId, String guestTokenHash) {
        Objects.requireNonNull(requestId, "requestId");
        RecommendationRequest found = tx(() -> requests.findById(requestId)).orElseThrow(RecommendationService::notFound);
        if (!found.isAccessibleBy(requesterId, guestTokenHash)) {
            throw notFound();
        }
        return found;
    }

    private <T> T tx(Supplier<T> action) {
        return unitOfWork.execute(action);
    }

    private static RecommendationOutcomeView toOutcomeView(RecommendationRequest request) {
        int repairs = request.result() == null ? 0 : request.result().repairIterations();
        return new RecommendationOutcomeView(request.id(), request.status(), request.constraints(),
                request.builds(), repairs);
    }

    private static DomainException notFound() {
        return new DomainException(RecommendationErrorCode.RECOMMENDATION_NOT_FOUND,
                "Không tìm thấy yêu cầu gợi ý cấu hình.", Map.of());
    }

    private static DomainException invalidInput(String field, String message) {
        return new DomainException(RecommendationErrorCode.RECOMMENDATION_INVALID_INPUT,
                "Yêu cầu gợi ý cấu hình không hợp lệ.", Map.of(), List.of(new FieldIssue(field, message)));
    }

    private record Pipeline(RecommendationStatus status, List<RecommendedBuild> builds, int repairIterations) {

        static Pipeline fallback() {
            return new Pipeline(RecommendationStatus.FALLBACK, List.of(), 0);
        }

        static Pipeline completed(List<RecommendedBuild> builds, int rounds) {
            return new Pipeline(RecommendationStatus.COMPLETED, builds, rounds);
        }

        static Pipeline noValidBuild(List<RecommendedBuild> builds, int rounds) {
            return new Pipeline(RecommendationStatus.NO_VALID_BUILD, builds, rounds);
        }
    }

    private record Repaired(String explanation, List<CandidateLine> lines, BuildEvaluation evaluation,
                            int iterations) {
    }
}
