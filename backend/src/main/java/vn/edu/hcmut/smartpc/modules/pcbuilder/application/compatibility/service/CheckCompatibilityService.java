package vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.service;

import java.util.Objects;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.in.CheckCompatibilityUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.compatibility.port.out.RuleSetCachePort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.engine.CompatibilityEngine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.BuildSnapshot;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.CompatibilityReport;

/** Điều phối kiểm tra tương thích bằng engine thuần và snapshot rule đang hiệu lực. */
public final class CheckCompatibilityService implements CheckCompatibilityUseCase {

    private final RuleSetCachePort ruleSetCache;
    private final CompatibilityEngine engine;

    public CheckCompatibilityService(RuleSetCachePort ruleSetCache, CompatibilityEngine engine) {
        this.ruleSetCache = Objects.requireNonNull(ruleSetCache, "ruleSetCache");
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    @Override
    public CompatibilityReport check(BuildSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "snapshot");
        return engine.evaluate(snapshot, ruleSetCache.current());
    }
}
