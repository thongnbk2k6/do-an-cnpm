package vn.edu.hcmut.smartpc.modules.pcbuilder.support;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.NOW;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.id;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.support.PcBuilderTestSupport.product;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.ActiveRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleConfig;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleSet;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin.StandardRules;

/** Complete specifications let regression tests distinguish warnings from actual violations. */
public final class BuilderRegressionFixtures {
    private BuilderRegressionFixtures() { }

    public static List<ProductView> completeCatalog() {
        return new ArrayList<>(List.of(
                product(1, ProductCategory.CPU, 500, 20, Map.of("socket", "AM5",
                        "cpu_max_sustained_power_w", "142", "integrated_gpu", "true", "cooler_included", "true")),
                product(2, ProductCategory.MOTHERBOARD, 400, 20, Map.of("socket", "AM5",
                        "memory_type", "DDR5", "form_factor", "ATX", "memory_slots", "4",
                        "max_memory_gb", "64", "nvme_m2_slots", "2", "sata_ports", "2")),
                product(3, ProductCategory.MEMORY, 100, 20,
                        Map.of("memory_type", "DDR5", "modules", "1", "capacity_gb", "16")),
                product(4, ProductCategory.STORAGE, 200, 20,
                        Map.of("form_factor", "M2", "interface", "PCIe", "protocol", "NVMe")),
                product(5, ProductCategory.PSU, 250, 20, Map.of("wattage_w", "750", "form_factor", "ATX")),
                product(6, ProductCategory.CASE, 200, 20,
                        Map.of("max_motherboard_form_factor", "ATX", "psu_form_factor", "ATX"))));
    }

    public static List<BuildLine> completeLines() {
        return java.util.stream.IntStream.rangeClosed(1, 6).mapToObj(n -> new BuildLine(id(n), 1)).toList();
    }

    public static ProductView withSpec(ProductView product, String key, String value) {
        Map<String, String> specs = new HashMap<>(product.specs());
        if (value == null) {
            specs.remove(key);
        } else {
            specs.put(key, value);
        }
        return new ProductView(product.id(), product.category(), product.name(), product.unitPriceVnd(),
                product.active(), product.availableQuantity(), specs);
    }

    public static CheckCompatibilityUseCase realCompatibility() {
        List<ActiveRule> active = StandardRules.all().stream().map(rule -> {
            var descriptor = rule.descriptor();
            RuleConfig config = RuleConfig.create(UUID.nameUUIDFromBytes(rule.ruleCode().getBytes(java.nio.charset.StandardCharsets.UTF_8)),
                    descriptor, descriptor.defaultSeverity(), true, Map.of(),
                    descriptor.defaultMessageTemplate(), descriptor.defaultSuggestedAction(), NOW);
            return new ActiveRule(rule, config);
        }).toList();
        RuleSet rules = RuleSet.of(active, 1);
        CompatibilityEngine engine = new CompatibilityEngine();
        return snapshot -> engine.evaluate(snapshot, rules);
    }
}
