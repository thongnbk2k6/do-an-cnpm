package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public sealed interface RuleResult permits RuleResult.Violation, RuleResult.MissingData {
    
    List<UUID> productIds();

    static RuleResult violation(List<UUID> productIds, Map<String, Object> params) {
        return new Violation(productIds, params);
    }

    static RuleResult missingData(UUID productId, String productName, String specKey) {
        return new MissingData(productId, productName, specKey);
    }

    record Violation(
            List<UUID> productIds,
            Map<String, Object> params) implements RuleResult {
        public Violation {
            productIds = List.copyOf(productIds);
            params = Map.copyOf(params);
        }
    }

    record MissingData(
            UUID productId, 
            String productName,
            String specKey) implements RuleResult {
        public MissingData {
            Objects.requireNonNull(productId, "productId");
            Objects.requireNonNull(productName, "productName");
            Objects.requireNonNull(specKey, "specKey");
        }

        @Override 
        public List<UUID> productIds() {
            return List.of(productId);
        }
    }
}
