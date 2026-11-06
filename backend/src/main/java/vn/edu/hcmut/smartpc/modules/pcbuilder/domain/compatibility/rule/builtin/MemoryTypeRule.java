package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MEMORY_TYPE;;

public final class MemoryTypeRule implements CompatibilityRule {
    
    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.MEMORY_TYPE,
            "Loại RAM và bo mạch chủ",
            "Tất cả thanh RAM phải cùng loại (DDR4 hoặc DDR5) và phù hợp với bo mạch chủ.",
            Severity.BLOCKING,
            true,
            Set.of("memoryType", "boardMemoryType"),
            List.of(),
            "RAM {memoryType} không tương thích với bo mạch chủ hỗ trợ RAM {boardMemoryType}.",
            "Chọn RAM đúng loại mà bo mạch chủ hỗ trợ.");

    @Override 
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override 
    public Set<String> usedSpecKeys() {
        return Set.of(MEMORY_TYPE);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.MEMORY, Set.of(MEMORY_TYPE),
                ProductCategory.MOTHERBOARD, Set.of(MEMORY_TYPE));
    }

    @Override 
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(parameters, "prameters");

        ComponentView mb = snapshot.one(ProductCategory.MOTHERBOARD).orElse(null);
        List<ComponentView> rams = snapshot.all(ProductCategory.MEMORY);
        if (mb == null || rams.isEmpty()) return List.of();

        List<RuleResult> results = new ArrayList<>();
        Optional<String> mbType = mb.specs().text(MEMORY_TYPE);
        if (mbType.isEmpty()) {
            results.add(RuleResult.missingData(mb.productId(), mb.name(), MEMORY_TYPE));
        }

        for (ComponentView ram : rams) {
            Optional<String> ramType = ram.specs().text(MEMORY_TYPE);
            if (ramType.isEmpty()) {
                results.add(RuleResult.missingData(ram.productId(), ram.name(), MEMORY_TYPE));
            } else if (mbType.isPresent() && !ramType.get().equals(mbType.get())) {
                results.add(RuleResult.violation(List.of(ram.productId(), mb.productId()), 
                        Map.of("memoryType", ramType.get(), "boardMemoryType", mbType.get())));
            }
        }

        return results;
    }
}
