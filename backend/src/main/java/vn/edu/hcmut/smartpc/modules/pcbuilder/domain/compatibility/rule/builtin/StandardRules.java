package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.builtin;

import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.rule.CompatibilityRule;

import java.util.List;

public final class StandardRules {

    private StandardRules() {
    }

    public static List<CompatibilityRule> all() {
        return List.of(
                new CpuMotherboardSocketRule(),
                new MemoryTypeRule(),
                new CaseFormFactorRule(),
                new PsuWattageRule(),
                new MemoryCapacityRule(),
                new GpuLengthRule(),
                new CoolerSocketRule(),
                new CoolerHeightRule(),
                new CoolerTdpRule(),
                new StorageInterfaceRule(),
                new PsuCaseFitRule(),
                new GpuPresenceRule());
    }
}
