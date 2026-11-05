package vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.AlternativeEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.AddItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.CreateBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.UpdateBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildCommands.UpdateItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildEvaluationView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildLine;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.AddItemResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.BuildDetailView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.BuildView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.BuildViews.ItemView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.in.ManageBuildUseCase;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.PCBuildRepository;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductCatalogPort;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.ProductView;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.builder.port.out.UnitOfWork;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageResult;
import vn.edu.hcmut.smartpc.modules.pcbuilder.application.common.model.PageSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.BuildErrorCode;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.BuildItem;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.LineSpec;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.model.PCBuild;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.builder.policy.BuildCompositionPolicy;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.compatibility.model.ProductCategory;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.DomainException;
import vn.edu.hcmut.smartpc.modules.pcbuilder.domain.error.FieldIssue;

/** Application use case for customer-owned saved builds. */
public final class BuildManagementService implements ManageBuildUseCase {

    private static final String COPY_PREFIX = "Bản sao của ";

    private final PCBuildRepository builds;
    private final ProductCatalogPort catalog;
    private final BuildEvaluationUseCase evaluation;
    private final UnitOfWork unitOfWork;
    private final Clock clock;
    private final Supplier<UUID> newId;

    public BuildManagementService(PCBuildRepository builds, ProductCatalogPort catalog,
                                  BuildEvaluationUseCase evaluation, UnitOfWork unitOfWork,
                                  Clock clock, Supplier<UUID> newId) {
        this.builds = Objects.requireNonNull(builds, "builds");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.evaluation = Objects.requireNonNull(evaluation, "evaluation");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.newId = Objects.requireNonNull(newId, "newId");
    }

    @Override
    public BuildView create(UUID customerId, CreateBuild command) {
        Objects.requireNonNull(command, "command");
        return unitOfWork.execute(() -> {
            Objects.requireNonNull(customerId, "customerId");
            List<LineSpec> requested = command.items().stream()
                    .map(line -> new LineSpec(line.productId(), line.quantity())).toList();
            BuildCompositionPolicy.requireWellFormed(requested);
            Map<UUID, ProductView> products = requireProducts(
                    requested.stream().map(LineSpec::productId).toList(), "items");
            List<BuildItem> items = resolveItems(requested, products);
            BuildCompositionPolicy.requireValid(items);

            Instant now = clock.instant();
            PCBuild build = PCBuild.create(newId.get(), customerId, command.name(), command.targetBudgetVnd(), now);
            for (BuildItem item : items) {
                build.addItem(item.productId(), item.category(), item.quantity(), now);
            }
            return toView(builds.save(build));
        });
    }

    @Override
    public PageResult<BuildView> list(UUID customerId, PageSpec page) {
        Objects.requireNonNull(customerId, "customerId");
        PageResult<PCBuild> found = builds.findPageByCustomerId(customerId, page);
        return new PageResult<>(found.content().stream().map(BuildManagementService::toView).toList(),
                found.page(), found.size(), found.totalElements());
    }

    @Override
    public BuildDetailView get(UUID customerId, UUID buildId) {
        PCBuild build = loadOwned(customerId, buildId);
        return new BuildDetailView(toView(build), evaluate(build));
    }

    @Override
    public BuildView update(UUID customerId, UUID buildId, Long expectedVersion, UpdateBuild command) {
        Objects.requireNonNull(command, "command");
        if (command.name() == null && command.targetBudgetVnd() == null && !command.clearTargetBudget()) {
            throw invalidUpdate("At least one build field must be supplied.", "name");
        }
        if (command.clearTargetBudget() && command.targetBudgetVnd() != null) {
            throw invalidUpdate("Set or clear the target budget, not both.", "targetBudgetVnd");
        }
        Instant now = clock.instant();
        return unitOfWork.execute(() -> {
            PCBuild build = loadOwned(customerId, buildId);
            build.requireVersion(expectedVersion);
            if (command.name() != null) {
                build.rename(command.name(), now);
            }
            if (command.clearTargetBudget()) {
                build.changeBudget(null, now);
            } else if (command.targetBudgetVnd() != null) {
                build.changeBudget(command.targetBudgetVnd(), now);
            }
            return toView(builds.save(build));
        });
    }

    @Override
    public void delete(UUID customerId, UUID buildId, Long expectedVersion) {
        unitOfWork.execute(() -> {
            PCBuild build = loadOwned(customerId, buildId);
            build.requireVersion(expectedVersion);
            builds.delete(build.id());
        });
    }

    @Override
    public BuildView copy(UUID customerId, UUID buildId) {
        Instant now = clock.instant();
        UUID copyId = newId.get();
        return unitOfWork.execute(() -> {
            PCBuild source = loadOwned(customerId, buildId);
            PCBuild copy = source.copyAs(copyId, copyName(source.name()), now);
            return toView(builds.save(copy));
        });
    }

    @Override
    public AddItemResult addItem(UUID customerId, UUID buildId, Long expectedVersion, AddItem command) {
        Objects.requireNonNull(command, "command");
        Instant now = clock.instant();
        return unitOfWork.execute(() -> {
            PCBuild build = loadOwned(customerId, buildId);
            build.requireVersion(expectedVersion);
            ProductView product = requireProducts(List.of(command.productId()), "productId").get(command.productId());
            Optional<UUID> replaced = build.addItem(product.id(), product.category(), command.quantity(), now);
            return new AddItemResult(toView(builds.save(build)), replaced.orElse(null));
        });
    }

    @Override
    public BuildView updateItem(UUID customerId, UUID buildId, UUID productId,
                                Long expectedVersion, UpdateItem command) {
        Objects.requireNonNull(productId, "productId");
        Objects.requireNonNull(command, "command");
        if (command.newProductId() == null && command.quantity() == null) {
            throw invalidUpdate("A replacement product or quantity is required.", "productId");
        }
        Instant now = clock.instant();
        return unitOfWork.execute(() -> {
            PCBuild build = loadOwned(customerId, buildId);
            build.requireVersion(expectedVersion);
            BuildItem current = build.findItem(productId)
                    .orElseThrow(() -> itemNotFound(productId));
            UUID targetId = command.newProductId() == null ? productId : command.newProductId();
            ProductCategory targetCategory = current.category();
            if (!targetId.equals(productId)) {
                ProductView replacement = requireProducts(List.of(targetId), "productId").get(targetId);
                targetCategory = replacement.category();
            }
            int quantity = command.quantity() == null ? current.quantity() : command.quantity();
            build.updateItem(productId, targetId, targetCategory, quantity, now);
            return toView(builds.save(build));
        });
    }

    @Override
    public void removeItem(UUID customerId, UUID buildId, UUID productId, Long expectedVersion) {
        Instant now = clock.instant();
        unitOfWork.execute(() -> {
            PCBuild build = loadOwned(customerId, buildId);
            build.requireVersion(expectedVersion);
            build.removeItem(productId, now);
            builds.save(build);
        });
    }

    @Override
    public BuildEvaluationView validate(UUID customerId, UUID buildId) {
        return evaluate(loadOwned(customerId, buildId));
    }

    @Override
    public BuildEvaluationView validateForPurchase(UUID customerId, UUID buildId) {
        BuildEvaluationView view = validate(customerId, buildId);
        if (!view.valid()) {
            throw new DomainException(BuildErrorCode.BUILD_NOT_PURCHASABLE,
                    "The build is not valid for purchase.", Map.of("buildId", buildId));
        }
        return view;
    }

    @Override
    public List<AlternativeEvaluationView> alternatives(UUID customerId, UUID buildId, UUID productId, int limit) {
        Objects.requireNonNull(customerId, "customerId cannot be null");
        Objects.requireNonNull(buildId, "buildId cannot be null");
        Objects.requireNonNull(productId, "productId cannot be null");
        PCBuild build = loadOwned(customerId, buildId);
        if (build.findItem(productId).isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_ITEM_NOT_FOUND,
                    "Product was not found in the build.", Map.of("productId", productId));
        }
        List<BuildLine> lines = build.items().stream()
                .map(item -> new BuildLine(item.productId(), item.quantity())).toList();
        return evaluation.alternatives(lines, productId, build.targetBudgetVnd(), limit);
    }

    private BuildEvaluationView evaluate(PCBuild build) {
        List<BuildLine> lines = build.items().stream()
                .map(item -> new BuildLine(item.productId(), item.quantity())).toList();
        return evaluation.evaluate(lines, build.targetBudgetVnd());
    }

    private PCBuild loadOwned(UUID customerId, UUID buildId) {
        Objects.requireNonNull(customerId, "customerId");
        Objects.requireNonNull(buildId, "buildId");
        return builds.findByIdAndCustomerId(buildId, customerId)
                .orElseThrow(() -> new DomainException(BuildErrorCode.BUILD_NOT_FOUND,
                        "Build was not found.", Map.of("buildId", buildId)));
    }

    private Map<UUID, ProductView> requireProducts(List<UUID> ids, String fieldPrefix) {
        if (ids.isEmpty()) {
            return Map.of();
        }
        List<UUID> distinctIds = ids.stream().distinct().toList();
        Map<UUID, ProductView> found = new HashMap<>();
        catalog.findByIds(distinctIds).forEach(product -> found.put(product.id(), product));
        List<FieldIssue> issues = new ArrayList<>();
        List<UUID> unknown = new ArrayList<>();
        for (int index = 0; index < ids.size(); index++) {
            UUID id = ids.get(index);
            if (!found.containsKey(id)) {
                unknown.add(id);
                String field = ids.size() == 1 ? fieldPrefix : fieldPrefix + "[" + index + "].productId";
                issues.add(new FieldIssue(field, "Product was not found in the catalog."));
            }
        }
        if (!issues.isEmpty()) {
            throw new DomainException(BuildErrorCode.BUILD_PRODUCT_UNKNOWN,
                    "One or more products were not found in the catalog.", Map.of("productIds", unknown), issues);
        }
        return found;
    }

    private static List<BuildItem> resolveItems(List<LineSpec> requested, Map<UUID, ProductView> products) {
        return requested.stream().map(line -> {
            ProductView product = products.get(line.productId());
            return new BuildItem(line.productId(), product.category(), line.quantity());
        }).toList();
    }

    private static BuildView toView(PCBuild build) {
        List<ItemView> items = build.items().stream()
                .map(item -> new ItemView(item.productId(), item.category(), item.quantity())).toList();
        return new BuildView(build.id(), build.name(), build.targetBudgetVnd(), build.version(), items,
                build.createdAt(), build.updatedAt());
    }

    private static DomainException itemNotFound(UUID productId) {
        return new DomainException(BuildErrorCode.BUILD_ITEM_NOT_FOUND,
                "The build item was not found.", Map.of("productId", productId));
    }

    private static DomainException invalidUpdate(String message, String field) {
        return new DomainException(BuildErrorCode.BUILD_INVALID_UPDATE, message, Map.of(),
                List.of(new FieldIssue(field, message)));
    }

    private static String copyName(String name) {
        int maxSourcePoints = PCBuild.NAME_MAX_LENGTH - COPY_PREFIX.codePointCount(0, COPY_PREFIX.length());
        int sourcePoints = name.codePointCount(0, name.length());
        String truncated = sourcePoints <= maxSourcePoints ? name
                : name.substring(0, name.offsetByCodePoints(0, maxSourcePoints));
        return COPY_PREFIX + truncated;
    }
}
