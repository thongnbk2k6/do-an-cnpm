package vn.edu.hcmut.smartpc.modules.recommendation.domain.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.BuildIssue;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidateLine;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.CandidatePool;
import vn.edu.hcmut.smartpc.modules.recommendation.domain.model.PoolProduct;

public final class CandidateRepair {

    public static final int MAX_REPAIR_ITERATIONS = 3;

    public record Step(List<CandidateLine> lines, Set<UUID> rejected) {
    }

    private CandidateRepair() {
    }

    public static Optional<Step> repair(List<CandidateLine> lines, List<BuildIssue> issues, CandidatePool pool,
                                        long budgetVnd, Set<UUID> rejected) {
        Set<UUID> blocking = issues.stream()
                .filter(issue -> issue.blocking() || "AVAILABILITY".equals(issue.kind()))
                .flatMap(issue -> issue.productIds().stream())
                .collect(Collectors.toSet());
        if (blocking.isEmpty()) {
            return Optional.empty();
        }
        Set<UUID> banned = new LinkedHashSet<>(rejected);
        List<CandidateLine> next = new ArrayList<>(lines);
        boolean changed = false;
        for (int index = 0; index < lines.size(); index++) {
            CandidateLine line = lines.get(index);
            if (!blocking.contains(line.productId())) {
                continue;
            }
            banned.add(line.productId());
            long usedByOthers = 0;
            for (int other = 0; other < next.size(); other++) {
                if (other != index) {
                    usedByOthers = Math.addExact(usedByOthers, lineCost(next.get(other), pool));
                }
            }
            long remaining = budgetVnd - usedByOthers;
            Optional<PoolProduct> replacement = pickReplacement(line, pool, next, banned, remaining);
            if (replacement.isPresent()) {
                next.set(index, new CandidateLine(line.category(), replacement.get().productId(), line.quantity()));
                changed = true;
                break;
            }
        }
        return changed ? Optional.of(new Step(List.copyOf(next), Set.copyOf(banned))) : Optional.empty();
    }

    private static Optional<PoolProduct> pickReplacement(CandidateLine line, CandidatePool pool,
                                                         List<CandidateLine> current, Set<UUID> banned,
                                                         long remaining) {
        List<PoolProduct> options = pool.products(line.category()).stream()
                .filter(product -> product.availableQuantity() >= line.quantity())
                .filter(product -> !banned.contains(product.productId()))
                .filter(product -> current.stream().noneMatch(other -> other.productId().equals(product.productId())))
                .toList();
        long lineCap = remaining / Math.max(1, line.quantity());
        Optional<PoolProduct> affordable = options.stream()
                .filter(product -> product.unitPriceVnd() <= lineCap)
                .max(Comparator.comparingLong(PoolProduct::unitPriceVnd)
                        .thenComparing(PoolProduct::productId, Comparator.reverseOrder()));
        if (affordable.isPresent()) {
            return affordable;
        }
        return options.stream()
                .min(Comparator.comparingLong(PoolProduct::unitPriceVnd).thenComparing(PoolProduct::productId));
    }

    private static long lineCost(CandidateLine line, CandidatePool pool) {
        return pool.find(line.productId())
                .map(product -> Math.multiplyExact(product.unitPriceVnd(), line.quantity()))
                .orElse(0L);
    }
}
