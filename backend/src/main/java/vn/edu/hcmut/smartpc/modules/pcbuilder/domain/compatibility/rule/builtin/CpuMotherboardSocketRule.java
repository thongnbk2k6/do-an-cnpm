package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ComponentView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.Severity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleParameters;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.RuleTypeDescriptor;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

import static vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.support.SpecKeys.SOCKET;

public final class CpuMotherboardSocketRule implements CompatibilityRule {
    
    private static final RuleTypeDescriptor DESCRIPTOR = new RuleTypeDescriptor(
            RuleCodes.CPU_MOTHERBOARD_SOCKET,
            "Socket CPU và bo mạch chủ",
            "CPU phải sử dụng cùng loại socket với bo mạch chủ.",
            Severity.BLOCKING,
            true,
            Set.of("cpuSocket", "boardSocket"),
            List.of(),
            "Socket {cpuSocket} của CPU không khớp với socket {boardSocket} của bo mạch chủ.",
            "Chọn CPU hoặc bo mạch chủ có cùng loại socket.");

    @Override 
    public RuleTypeDescriptor descriptor() {
        return DESCRIPTOR;
    }

    @Override 
    public Set<String> usedSpecKeys() {
        return Set.of(SOCKET);
    }

    @Override
    public Map<ProductCategory, Set<String>> usedSpecKeysByCategory() {
        return Map.of(ProductCategory.CPU, Set.of(SOCKET), ProductCategory.MOTHERBOARD, Set.of(SOCKET));
    }

    @Override 
    public List<RuleResult> evaluate(BuildSnapshot snapshot, RuleParameters parameters) {
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(parameters, "parameters");

        ComponentView cpu = snapshot.one(ProductCategory.CPU).orElse(null);
        ComponentView mb = snapshot.one(ProductCategory.MOTHERBOARD).orElse(null);
        if (cpu == null || mb == null) return List.of();

        List<RuleResult> results = new ArrayList<>();
        String cpuSocket = cpu.specs().text(SOCKET).orElse(null);
        String mbSocket = mb.specs().text(SOCKET).orElse(null);
        
        if (cpuSocket == null) {
            results.add(RuleResult.missingData(cpu.productId(), cpu.name(), SOCKET));
        }
        if (mbSocket == null) {
            results.add(RuleResult.missingData(mb.productId(), mb.name(), SOCKET));
        }
        if (cpuSocket != null && mbSocket != null && !cpuSocket.equals(mbSocket)) {
            results.add(RuleResult.violation(List.of(cpu.productId(), mb.productId()), 
                    Map.of("cpuSocket", cpuSocket, "boardSocket", mbSocket)));
        }

        return results;
    }
}
