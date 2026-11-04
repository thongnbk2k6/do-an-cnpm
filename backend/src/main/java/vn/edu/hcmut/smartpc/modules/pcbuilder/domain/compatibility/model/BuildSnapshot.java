package vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record BuildSnapshot(
    List<ComponentView> components
) {
    
    public BuildSnapshot {
        components = List.copyOf(components);
    }

    public List<ComponentView> all(ProductCategory category) {
        return components.stream().filter(c -> c.category().equals(category)).toList();
    }

    public Optional<ComponentView> one(ProductCategory category) {
        return components.stream().filter(c -> c.category().equals(category)).findFirst();
    }

    public BuildSnapshot replacing(UUID removedProductId, ComponentView replacement) {
        List<ComponentView> next = new ArrayList<>(components.size());
        boolean removed = false;

        for (ComponentView component : components) {
            if (!removed && component.productId().equals(removedProductId)) {
                next.add(replacement);
                removed = true;
            } else {
                next.add(component);
            }
        }

        if (!removed) {
            throw new IllegalArgumentException("removedProductId is not part of this snapshot");
        }
        return new BuildSnapshot(next);
    }
}
