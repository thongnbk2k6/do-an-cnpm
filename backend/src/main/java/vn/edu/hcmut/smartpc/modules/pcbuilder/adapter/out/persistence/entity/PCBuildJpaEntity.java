package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.hibernate.annotations.BatchSize;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;

@Entity
@Table(name = "pc_build")
public class PCBuildJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "customer_id", nullable = false)
    private UUID customerId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "target_budget")
    private Long targetBudget;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "build", cascade = CascadeType.ALL, orphanRemoval = true,
            fetch = FetchType.LAZY)
    @BatchSize(size = 50)
    private List<BuildItemJpaEntity> items = new ArrayList<>();

    protected PCBuildJpaEntity() { }

    public static PCBuildJpaEntity newEntity(UUID id) {
        PCBuildJpaEntity entity = new PCBuildJpaEntity();
        entity.id = id;
        return entity;
    }

    public void applyFrom(UUID customerId, String name, Long targetBudget, Instant createdAt, Instant updatedAt,
                          List<BuildItem> domainItems) {
        this.customerId = customerId;
        this.name = name;
        this.targetBudget = targetBudget;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        syncItems(domainItems);
    }

    private void syncItems(List<BuildItem> domainItems) {
        Set<UUID> desiredIds = domainItems.stream().map(BuildItem::productId)
                .collect(Collectors.toCollection(HashSet::new));
        items.removeIf(item -> !desiredIds.contains(item.getProductId()));
        Map<UUID, BuildItemJpaEntity> existing = items.stream()
                .collect(Collectors.toMap(BuildItemJpaEntity::getProductId, Function.identity()));
        for (BuildItem item : domainItems) {
            BuildItemJpaEntity current = existing.get(item.productId());
            if (current == null) {
                items.add(new BuildItemJpaEntity(this, item.productId(), item.category().name(), item.quantity()));
            } else {
                current.update(item.category().name(), item.quantity());
            }
        }
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public String getName() { return name; }
    public Long getTargetBudget() { return targetBudget; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<BuildItemJpaEntity> getItems() { return items; }
}
