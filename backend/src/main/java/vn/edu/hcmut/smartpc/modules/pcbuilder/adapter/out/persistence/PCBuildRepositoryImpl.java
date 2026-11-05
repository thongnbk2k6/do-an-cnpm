package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.BuildItemJpaEntity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity.PCBuildJpaEntity;
import vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.repository.PCBuildJpaRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;

@Repository
public class PCBuildRepositoryImpl implements PCBuildRepository {

    private static final Sort NEWEST_FIRST = Sort.by(
            Sort.Order.desc("updatedAt"), Sort.Order.desc("id"));

    private final PCBuildJpaRepository jpa;

    public PCBuildRepositoryImpl(PCBuildJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PCBuild> findByIdAndCustomerId(UUID buildId, UUID customerId) {
        return jpa.findByIdAndCustomerId(buildId, customerId).map(PCBuildRepositoryImpl::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<PCBuild> findPageByCustomerId(UUID customerId, PageSpec page) {
        Page<PCBuildJpaEntity> result = jpa.findByCustomerId(customerId,
                PageRequest.of(page.page(), page.size(), NEWEST_FIRST));
        List<PCBuild> content = result.getContent().stream().map(PCBuildRepositoryImpl::toDomain).toList();
        return new PageResult<>(content, page.page(), page.size(), result.getTotalElements());
    }

    @Override
    @Transactional
    public PCBuild save(PCBuild build) {
        PCBuildJpaEntity entity = jpa.findById(build.id())
                .orElseGet(() -> PCBuildJpaEntity.newEntity(build.id()));
        entity.applyFrom(build.customerId(), build.name(), build.targetBudgetVnd(),
                build.createdAt(), build.updatedAt(), build.items());
        return toDomain(jpa.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public void delete(UUID buildId) {
        jpa.deleteById(buildId);
    }

    private static PCBuild toDomain(PCBuildJpaEntity entity) {
        List<BuildItem> items = entity.getItems().stream()
                .map(PCBuildRepositoryImpl::toDomainItem)
                .sorted(Comparator.comparing((BuildItem item) -> item.category().name())
                        .thenComparing(BuildItem::productId))
                .toList();
        return PCBuild.restore(entity.getId(), entity.getCustomerId(), entity.getName(), entity.getTargetBudget(),
                items, entity.getVersion(), entity.getCreatedAt(), entity.getUpdatedAt());
    }

    private static BuildItem toDomainItem(BuildItemJpaEntity entity) {
        if (entity.getCategory() == null) {
            throw new IllegalStateException("build_item.category must be backfilled before reading saved builds.");
        }
        try {
            return new BuildItem(entity.getProductId(), ProductCategory.valueOf(entity.getCategory()),
                    entity.getQuantity());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("build_item has an unsupported component category.", exception);
        }
    }
}
