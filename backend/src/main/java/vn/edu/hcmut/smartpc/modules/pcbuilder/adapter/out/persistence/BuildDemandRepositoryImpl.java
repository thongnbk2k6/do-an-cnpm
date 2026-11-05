package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.repository.BuildItemJpaRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.BuildDemandPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

// Triển khai BuildDemandPort bằng truy vấn JPQL trên bảng build_item và pc_build.
@Component
public class BuildDemandRepositoryImpl implements BuildDemandPort {

    private final BuildItemJpaRepository items;

    public BuildDemandRepositoryImpl(BuildItemJpaRepository items) {
        this.items = Objects.requireNonNull(items, "items cannot be null");
    }

    @Override
    @Transactional(readOnly = true)
    public List<DemandRow> topSelectedComponents(Instant from, Instant to, int limit) {
        return items.findTopSelected(from, to, PageRequest.of(0, limit)).stream()
                .map(row -> new DemandRow(row.getProductId(), ProductCategory.valueOf(row.getCategory()),
                        row.getSelectionCount()))
                .toList();
    }
}
