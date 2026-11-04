// Outbound adapter for retrieving validated PC builds
package vn.edu.hcmut.smartpc.modules.commerce.adapter.out;

import org.springframework.stereotype.Component;
import vn.edu.hcmut.smartpc.modules.commerce.application.port.out.PcBuilderPort;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class PcBuilderAdapter implements PcBuilderPort {
    private final Map<UUID, BuildSnapshot> buildStore = new ConcurrentHashMap<>();

    @Override
    public Optional<BuildSnapshot> findBuildById(UUID buildId) { return Optional.ofNullable(buildStore.get(buildId)); }

    public void putBuild(BuildSnapshot build) { buildStore.put(build.buildId(), build); }
    public void clearAll() { buildStore.clear(); }
}