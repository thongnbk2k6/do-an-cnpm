package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.Set;
import java.util.UUID;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MEMORY_SLOTS;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MAX_MEMORY_GB;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.MODULES;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.CAPACITY_GB;

public final class MemoryCapacityRule implements CompatibilityRule {
    
    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.MEMORY_CAPACITY,
            "RAM slots and capacity",
            "The total number of RAM modules and total capacity must not exceed the motherboard's slot count and maximum supported capacity.",
            Severity.BLOCKING,
            false,
            Set.of("detail"),
            List.of(),
            "{detail}",
            "Reduce the number or capacity of RAM modules, or choose a motherboard that supports more.");

    @Override 
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override 
    public Set<String> usedSpecKeys() {
        return Set.of(MEMORY_SLOTS, MAX_MEMORY_GB, MODULES, CAPACITY_GB);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.MOTHERBOARD, Set.of(MEMORY_SLOTS, MAX_MEMORY_GB),
                ProductCategory.MEMORY, Set.of(MODULES, CAPACITY_GB));
    }

    @Override 
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(parameters, "parameters");

        ComponentView mb = snapshot.one(ProductCategory.MOTHERBOARD).orElse(null);
        List<ComponentView> rams = snapshot.all(ProductCategory.MEMORY);
        if (mb == null || rams.isEmpty()) return List.of();

        List<RuleResult> results = new ArrayList<>();
        List<UUID> involved = new ArrayList<>();
        involved.add(mb.productId());
        long usedSlots = 0;
        long usedGb = 0;

        for (ComponentView ram : rams) {
            OptionalLong modules = ram.specs().number(MODULES);
            OptionalLong capacity = ram.specs().number(CAPACITY_GB);
            if (modules.isEmpty()) {
                results.add(RuleResult.missingData(ram.productId(), ram.name(), MODULES));
            }
            if (capacity.isEmpty()) {
                results.add(RuleResult.missingData(ram.productId(), ram.name(), CAPACITY_GB));
            }
            // Known totals are lower bounds even when another specification is missing.
            if (modules.isPresent()) {
                usedSlots = Math.addExact(usedSlots, Math.multiplyExact(modules.getAsLong(), ram.quantity()));
            }
            if (capacity.isPresent()) {
                usedGb = Math.addExact(usedGb, Math.multiplyExact(capacity.getAsLong(), ram.quantity()));
            }
            involved.add(ram.productId());
        }

        OptionalLong maxSlots = mb.specs().number(MEMORY_SLOTS);
        OptionalLong maxGb = mb.specs().number(MAX_MEMORY_GB);
        if (maxSlots.isEmpty()) {
            results.add(RuleResult.missingData(mb.productId(), mb.name(), MEMORY_SLOTS));
        }
        if (maxGb.isEmpty()) {
            results.add(RuleResult.missingData(mb.productId(), mb.name(), MAX_MEMORY_GB));
        }

        if (maxSlots.isPresent() && usedSlots > maxSlots.getAsLong()) {
            results.add(RuleResult.violation(involved, 
                    Map.of("detail", "The total number of RAM modules (" + usedSlots + ") exceeds the number of motherboard slots (" + maxSlots.getAsLong() + ")")));
        }
        if (maxGb.isPresent() && usedGb > maxGb.getAsLong()) {
            results.add(RuleResult.violation(involved,
                    Map.of("detail", "The total RAM capacity (" + usedGb + " GB) exceeds the motherboard's maximum supported capacity (" + maxGb.getAsLong() + " GB)")));
        }

        return results;
    }
}
