package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.SOCKET;
import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.SUPPORTED_SOCKETS;

public final class CoolerSocketRule implements CompatibilityRule {

    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.COOLER_SOCKET,
            "CPU and cooler socket support",
            "The CPU socket must be included in the cooler's supported socket list.",
            Severity.BLOCKING,
            false,
            Set.of("cpuSocket", "coolerSockets"),
            List.of(),
            "The cooler does not support CPU socket {cpuSocket} (supported sockets: {coolerSockets}).",
            "Choose a cooler that supports the CPU socket.");

    @Override
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override
    public Set<String> usedSpecKeys() {
        return Set.of(SOCKET, SUPPORTED_SOCKETS);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.CPU, Set.of(SOCKET),
                ProductCategory.COOLER, Set.of(SUPPORTED_SOCKETS));
    }

    @Override
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Optional<ComponentView> cpu = snapshot.one(ProductCategory.CPU);
        Optional<ComponentView> cooler = snapshot.one(ProductCategory.COOLER);
        if (cpu.isEmpty() || cooler.isEmpty()) {
            return List.of();
        }

        ComponentView processor = cpu.get();
        ComponentView cooling = cooler.get();
        Optional<String> cpuSocket = processor.specs().text(SOCKET);
        List<String> supportedSockets = cooling.specs().list(SUPPORTED_SOCKETS);
        List<RuleResult> results = new ArrayList<>(2);
        if (cpuSocket.isEmpty()) {
            results.add(RuleResult.missingData(processor.productId(), processor.name(), SOCKET));
        }
        if (supportedSockets.isEmpty()) {
            results.add(RuleResult.missingData(cooling.productId(), cooling.name(), SUPPORTED_SOCKETS));
        }
        if (cpuSocket.isPresent() && !supportedSockets.isEmpty() && !supportedSockets.contains(cpuSocket.get())) {
            results.add(RuleResult.violation(
                    List.of(cooling.productId(), processor.productId()),
                    Map.of("cpuSocket", cpuSocket.get(), "coolerSockets", String.join(", ", supportedSockets))));
        }
        return results;
    }
}
