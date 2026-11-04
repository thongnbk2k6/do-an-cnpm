// Outbound port to fetch validated PC build items via PCBuilder boundary
package vn.edu.hcmut.smartpc.modules.commerce.application.port.out;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PcBuilderPort {
    record BuildItemSnapshot(UUID productId, int quantity) {}
    record BuildSnapshot(UUID buildId, UUID customerId, boolean valid, boolean complete, List<BuildItemSnapshot> items) {}
    Optional<BuildSnapshot> findBuildById(UUID buildId);
}