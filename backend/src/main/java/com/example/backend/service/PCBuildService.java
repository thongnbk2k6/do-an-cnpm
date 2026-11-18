package com.example.backend.service;

import com.example.backend.dto.cart.CartResponse;
import com.example.backend.entity.BuildItem;
import com.example.backend.entity.PCBuild;
import com.example.backend.entity.Product;
import com.example.backend.entity.User;
import com.example.backend.repository.BuildItemRepository;
import com.example.backend.repository.PCBuildRepository;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.UserRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PCBuildService {
    private final PCBuildRepository builds;
    private final BuildItemRepository buildItems;
    private final UserRepository users;
    private final ProductRepository products;
    private final CompatibilityService compatibilityService;
    private final CartService cartService;

    public PCBuildService(PCBuildRepository builds, BuildItemRepository buildItems,
                          UserRepository users, ProductRepository products,
                          CompatibilityService compatibilityService, CartService cartService) {
        this.builds = builds;
        this.buildItems = buildItems;
        this.users = users;
        this.products = products;
        this.compatibilityService = compatibilityService;
        this.cartService = cartService;
    }

    @Transactional
    public BuildResponse create(UUID userId, String name, Long targetBudget) {
        validateBuildInfo(name, targetBudget);
        User user = lockUser(userId);
        PCBuild build = builds.save(new PCBuild(user, name, targetBudget));
        return toResponse(build, List.of());
    }

    @Transactional(readOnly = true)
    public BuildResponse get(UUID userId, UUID buildId) {
        PCBuild build = findOwnedBuild(userId, buildId);
        return toResponse(build, buildItems.findByBuildId(build.getId()));
    }

    @Transactional
    public BuildResponse update(UUID userId, UUID buildId, Map<String, Object> request) {
        if (!request.containsKey("name") && !request.containsKey("targetBudget")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No build fields supplied");
        }
        lockUser(userId);
        PCBuild build = findOwnedBuild(userId, buildId);
        String name = build.getName();
        Long budget = build.getTargetBudget();
        if (request.containsKey("name")) {
            Object value = request.get("name");
            if (value != null && !(value instanceof String)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid build name");
            name = (String) value;
        }
        if (request.containsKey("targetBudget")) {
            Object value = request.get("targetBudget");
            if (value != null && !(value instanceof Integer) && !(value instanceof Long)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid target budget");
            }
            budget = value == null ? null : ((Number) value).longValue();
        }
        validateBuildInfo(name, budget);
        build.setName(name);
        build.setTargetBudget(budget);
        return toResponse(build, buildItems.findByBuildId(buildId));
    }

    @Transactional(readOnly = true)
    public List<BuildResponse> list(UUID userId) {
        return builds.findByUserId(userId).stream()
                .map(build -> toResponse(build, buildItems.findByBuildId(build.getId())))
                .toList();
    }

    @Transactional
    public BuildResponse selectProduct(UUID userId, UUID buildId, UUID productId, int quantity) {
        if (quantity < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Quantity must be positive");
        }
        lockUser(userId);
        PCBuild build = findOwnedBuild(userId, buildId);
        Product selected = products.findByIdAndActiveTrue(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found or inactive"));
        List<BuildItem> currentItems = buildItems.findByBuildId(buildId);
        String category = selected.getCategory().getCode();
        BuildItem sameCategoryItem = currentItems.stream()
                .filter(item -> category.equals(item.getProduct().getCategory().getCode()))
                .findFirst().orElse(null);
        if (sameCategoryItem == null) {
            buildItems.save(new BuildItem(build, selected, quantity));
        } else if (sameCategoryItem.getProduct().getId().equals(productId)) {
            sameCategoryItem.setQuantity(quantity);
        } else {
            buildItems.delete(sameCategoryItem);
            buildItems.flush();
            buildItems.save(new BuildItem(build, selected, quantity));
        }
        buildItems.flush();
        return toResponse(build, buildItems.findByBuildId(buildId));
    }

    @Transactional
    public BuildResponse removeProduct(UUID userId, UUID buildId, UUID productId) {
        lockUser(userId);
        PCBuild build = findOwnedBuild(userId, buildId);
        BuildItem item = buildItems.findByBuildIdAndProductId(buildId, productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Build item not found"));
        buildItems.delete(item);
        buildItems.flush();
        return toResponse(build, buildItems.findByBuildId(buildId));
    }

    @Transactional
    public void delete(UUID userId, UUID buildId) {
        lockUser(userId);
        PCBuild build = findOwnedBuild(userId, buildId);
        buildItems.deleteAll(buildItems.findByBuildId(buildId));
        buildItems.flush();
        builds.delete(build);
    }

    @Transactional
    public CartResponse addToCart(UUID userId, UUID buildId) {
        lockUser(userId);
        PCBuild build = findOwnedBuild(userId, buildId);
        List<BuildItem> items = buildItems.findByBuildId(build.getId()).stream()
                .sorted(Comparator.comparing(item -> item.getProduct().getId())).toList();
        if (items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Build is empty");
        }
        CartResponse result = null;
        for (BuildItem item : items) {
            result = cartService.add(userId, item.getProduct().getId(), item.getQuantity());
        }
        return result;
    }

    private User lockUser(UUID userId) {
        return users.findForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
    }

    private PCBuild findOwnedBuild(UUID userId, UUID buildId) {
        return builds.findByIdAndUserId(buildId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Build not found"));
    }

    private void validateBuildInfo(String name, Long targetBudget) {
        if (name != null && name.length() > 120) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Build name is too long");
        }
        if (targetBudget != null && targetBudget < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Target budget cannot be negative");
        }
    }

    private BuildResponse toResponse(PCBuild build, List<BuildItem> items) {
        List<Product> selectedProducts = items.stream().map(BuildItem::getProduct).toList();
        List<BuildItemResponse> itemResponses = items.stream().map(item -> {
            Product product = item.getProduct();
            return new BuildItemResponse(product.getId(), product.getCategory().getCode(),
                    product.getName(), product.getPrice(), item.getQuantity(),
                    product.isActive(), product.getQuantity());
        }).toList();
        long total = 0;
        try {
            for (BuildItem item : items) {
                long subtotal = Math.multiplyExact(item.getProduct().getPrice(), (long) item.getQuantity());
                total = Math.addExact(total, subtotal);
            }
        } catch (ArithmeticException exception) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "Build total is too large");
        }
        return new BuildResponse(build.getId(), build.getName(), build.getTargetBudget(), total,
                itemResponses, compatibilityService.check(selectedProducts));
    }

    public record BuildItemResponse(UUID productId, String category, String name, long price,
                                    int quantity, boolean active, int availableQuantity) {}
    public record BuildResponse(UUID buildId, String name, Long targetBudget, long total,
                                List<BuildItemResponse> items,
                                List<CompatibilityService.CompatibilityResult> compatibility) {}
}
