package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class BuildItemId implements Serializable {
    private static final long serialVersionUID = 1L;

    @Column(name = "build_id", nullable = false)
    private UUID buildId;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    protected BuildItemId() { }

    public BuildItemId(UUID buildId, UUID productId) {
        this.buildId = Objects.requireNonNull(buildId, "buildId");
        this.productId = Objects.requireNonNull(productId, "productId");
    }

    public UUID getBuildId() { return buildId; }
    public UUID getProductId() { return productId; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BuildItemId that)) return false;
        return Objects.equals(buildId, that.buildId) && Objects.equals(productId, that.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(buildId, productId);
    }
}
