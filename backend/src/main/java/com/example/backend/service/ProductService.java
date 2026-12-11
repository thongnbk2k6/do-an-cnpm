package com.example.backend.service;

import com.example.backend.dto.product.*;
import com.example.backend.entity.Category;
import com.example.backend.entity.Product;
import com.example.backend.entity.SpecDefinition;
import com.example.backend.entity.SpecDefinitionId;
import com.example.backend.entity.SpecValueType;
import com.example.backend.repository.CategoryRepository;
import com.example.backend.repository.ProductRepository;
import com.example.backend.repository.SpecDefinitionRepository;
import jakarta.persistence.criteria.Predicate;
import com.example.backend.event.ProductChangedEvent;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final SpecDefinitionRepository specDefinitions;
    private final ApplicationEventPublisher events;
    private final PricingService pricing;
    private final Clock clock;
    private final AuditService audit;
    public ProductService(ProductRepository products, CategoryRepository categories, SpecDefinitionRepository specDefinitions,
                          ApplicationEventPublisher events, PricingService pricing, Clock clock, AuditService audit) {
        this.products = products; this.categories = categories; this.specDefinitions = specDefinitions;
        this.events = events; this.pricing = pricing; this.clock = clock; this.audit = audit;
    }

    @Transactional(readOnly = true)
    public ProductPageResponse list(String keyword, String category, String brand, Long minPrice,
                                    Long maxPrice, Boolean inStock, int page, int size, String sort) {
        return listProducts(keyword, category, brand, minPrice, maxPrice, inStock, page, size, sort, false);
    }

    @Transactional(readOnly = true)
    public ProductPageResponse listAdmin(String keyword, String category, String brand, Long minPrice,
                                         Long maxPrice, Boolean inStock, int page, int size, String sort) {
        return listProducts(keyword, category, brand, minPrice, maxPrice, inStock, page, size, sort, true);
    }

    private ProductPageResponse listProducts(String keyword, String category, String brand, Long minPrice,
                                             Long maxPrice, Boolean inStock, int page, int size, String sort, boolean includeInactive) {
        if (page < 0 || size < 1 || size > 100 || (minPrice != null && minPrice < 0)
                || (maxPrice != null && maxPrice < 0) || (minPrice != null && maxPrice != null && minPrice > maxPrice))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid pagination or price range");
        Sort ordering = switch (sort) {
            case "name,asc" -> Sort.by("name").ascending();
            case "name,desc" -> Sort.by("name").descending();
            case "price,asc" -> Sort.by("price").ascending();
            case "price,desc" -> Sort.by("price").descending();
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid sort");
        };
        Specification<Product> filter = (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (!includeInactive) predicates.add(cb.isTrue(root.get("active")));
            if (keyword != null && !keyword.isBlank()) {
                String term = "%" + keyword.trim().toLowerCase(Locale.ROOT).replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                predicates.add(cb.like(cb.lower(root.get("name")), term, '\\'));
            }
            if (category != null && !category.isBlank()) {
                // Cho phép nhiều category cách nhau bằng dấu phẩy, ví dụ nhóm Gear: KEYBOARD,MOUSE,HEADSET.
                var codes = java.util.Arrays.stream(category.split(",")).map(String::trim).filter(c -> !c.isEmpty())
                        .map(c -> c.toUpperCase(Locale.ROOT)).toList();
                if (!codes.isEmpty()) predicates.add(cb.upper(root.get("category").get("code")).in(codes));
            }
            if (brand != null && !brand.isBlank()) predicates.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase(Locale.ROOT)));
            if (minPrice != null) predicates.add(cb.ge(root.get("price"), minPrice));
            if (maxPrice != null) predicates.add(cb.le(root.get("price"), maxPrice));
            if (Boolean.TRUE.equals(inStock)) predicates.add(cb.greaterThan(root.get("quantity"), 0));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        var result = products.findAll(filter, PageRequest.of(page, size, ordering.and(Sort.by("id"))));
        // Trang admin hiển thị giá thường để sửa giá; trang khách gắn thêm thông tin flash sale (1 truy vấn cho cả trang).
        Map<UUID, FlashSaleInfo> sales = includeInactive ? Map.of() : pricing.flashSales(result.getContent(), clock.instant());
        return new ProductPageResponse(result.getContent().stream().map(p -> ProductResponse.from(p, sales.get(p.getId()))).toList(),
                page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID id) {
        Product p = products.findByIdAndActiveTrue(id).orElseThrow(ProductService::notFound);
        return ProductResponse.from(p, pricing.flashSales(List.of(p), clock.instant()).get(p.getId()));
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        String sku = request.sku().trim();
        if (products.existsBySku(sku)) throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        Category category = categories.findById(request.categoryId()).orElseThrow(ProductService::categoryNotFound);
        Product product = new Product(UUID.randomUUID(), sku, request.name().trim(), request.brand().trim(),
                request.description(), request.price(), request.quantity(), request.imageUrl(), category);
        applySpecifications(product, request.specifications() == null ? Map.of() : request.specifications());
        Product saved;
        try { saved = products.saveAndFlush(product); }
        catch (DataIntegrityViolationException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Product could not be created", ex); }
        audit.record("PRODUCT_CREATED", "PRODUCT", saved.getId(),
                saved.getSku() + " · " + saved.getName() + " · giá " + saved.getPrice() + " · tồn " + saved.getQuantity());
        return ProductResponse.from(saved);
    }

    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest r) {
        Product p = products.findForUpdate(id).orElseThrow(ProductService::notFound);
        if (r.quantity() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use inventory adjustments to change stock");
        // Ảnh chụp trước khi sửa để CRM biết cái gì thay đổi (đề xuất thông báo cho người theo dõi).
        long oldPrice = p.getPrice();
        String oldName = p.getName(), oldDescription = p.getDescription(), oldBrand = p.getBrand(), oldImage = p.getImageUrl();
        UUID oldCategory = p.getCategory().getId();
        Map<String, Object> oldSpecs = p.getSpecifications();
        if (r.name() != null) p.setName(r.name().trim());
        if (r.brand() != null) p.setBrand(r.brand().trim());
        if (r.description() != null) p.setDescription(r.description());
        if (r.price() != null) p.setPrice(r.price());
        if (r.imageUrl() != null) p.setImageUrl(r.imageUrl());
        Map<String, Object> specs = r.specifications();
        if (r.categoryId() != null && !r.categoryId().equals(p.getCategory().getId())) {
            // SpecDefinition phụ thuộc category: đổi category thì gán lại thông số theo category mới.
            if (specs == null) specs = p.getSpecifications();
            p.setCategory(categories.findById(r.categoryId()).orElseThrow(ProductService::categoryNotFound));
        }
        if (specs != null) applySpecifications(p, specs);

        List<String> infoChanges = new ArrayList<>();
        if (!Objects.equals(oldName, p.getName())) infoChanges.add("Đổi tên sản phẩm");
        if (!Objects.equals(oldDescription, p.getDescription())) infoChanges.add("Cập nhật mô tả");
        if (!Objects.equals(oldSpecs, p.getSpecifications())) infoChanges.add("Cập nhật thông số kỹ thuật");
        if (oldPrice != p.getPrice() || !infoChanges.isEmpty()) {
            events.publishEvent(ProductChangedEvent.price(p.getId(), oldPrice, p.getPrice(), infoChanges));
        }
        List<String> changes = new ArrayList<>();
        if (oldPrice != p.getPrice()) changes.add("giá " + oldPrice + " → " + p.getPrice());
        if (!Objects.equals(oldBrand, p.getBrand())) changes.add("hãng");
        if (!Objects.equals(oldImage, p.getImageUrl())) changes.add("ảnh");
        if (!oldCategory.equals(p.getCategory().getId())) changes.add("danh mục → " + p.getCategory().getCode());
        changes.addAll(infoChanges);
        if (!changes.isEmpty()) audit.record("PRODUCT_UPDATED", "PRODUCT", p.getId(), p.getSku() + ": " + String.join(", ", changes));
        return ProductResponse.from(p);
    }

    @Transactional
    public ProductResponse setStatus(UUID id, boolean active) {
        Product p = products.findForUpdate(id).orElseThrow(ProductService::notFound);
        if (p.isActive() != active) {
            p.setActive(active);
            audit.record(active ? "PRODUCT_ACTIVATED" : "PRODUCT_DEACTIVATED", "PRODUCT", p.getId(), p.getSku());
        }
        return ProductResponse.from(p);
    }
    @Transactional
    public void delete(UUID id) {
        Product product = products.findForUpdate(id).orElseThrow(ProductService::notFound);
        String label = product.getSku() + " · " + product.getName();
        try {
            products.delete(product);
            products.flush();
            audit.record("PRODUCT_DELETED", "PRODUCT", id, label);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa sản phẩm đã được sử dụng trong giỏ hàng, đơn hàng, cấu hình hoặc lịch sử kho. Hãy ngừng bán sản phẩm.", ex);
        }
    }
    /**
     * Gán thông số qua SpecDefinition của category. Key chưa có định nghĩa sẽ được tạo mới với kiểu suy ra từ giá trị
     * để form quản trị hiện tại vẫn dùng được; giá trị sai kiểu so với định nghĩa đã có trả 400.
     */
    private void applySpecifications(Product product, Map<String, Object> specs) {
        for (String key : specs.keySet()) {
            if (key == null || !key.matches("[A-Za-z0-9_]{1,60}")) throw bad("Invalid specification key: " + key);
        }
        try {
            product.applySpecifications(specs, key -> specDefinitions
                    .findById(new SpecDefinitionId(product.getCategory().getId(), key))
                    .orElseGet(() -> specDefinitions.save(new SpecDefinition(product.getCategory(), key,
                            SpecValueType.infer(specs.get(key)), null, false))));
        } catch (IllegalArgumentException ex) {
            throw bad(ex.getMessage());
        }
    }
    private static ResponseStatusException bad(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"); }
    private static ResponseStatusException categoryNotFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"); }
}
