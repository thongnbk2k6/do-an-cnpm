package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "build_item")
public class BuildItemJpaEntity {

    @EmbeddedId
    private BuildItemId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("buildId")
    @JoinColumn(name = "build_id", nullable = false)
    private PCBuildJpaEntity build;

    @Column(name = "category", nullable = false, length = 30)
    private String category;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    protected BuildItemJpaEntity() { }

    BuildItemJpaEntity(PCBuildJpaEntity build, UUID productId, String category, int quantity) {
        this.build = Objects.requireNonNull(build, "build");
        this.id = new BuildItemId(build.getId(), productId);
        this.category = Objects.requireNonNull(category, "category");
        this.quantity = quantity;
    }

    void update(String category, int quantity) {
        this.category = Objects.requireNonNull(category, "category");
        this.quantity = quantity;
    }

    public UUID getProductId() { return id.getProductId(); }
    public String getCategory() { return category; }
    public int getQuantity() { return quantity; }
}
