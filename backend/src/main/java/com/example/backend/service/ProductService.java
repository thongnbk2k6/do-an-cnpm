package com.example.backend.service;

import com.example.backend.dto.product.*;
import com.example.backend.entity.Category;
import com.example.backend.entity.Product;
import com.example.backend.repository.CategoryRepository;
import com.example.backend.repository.ProductRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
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
    public ProductService(ProductRepository products, CategoryRepository categories) {
        this.products = products; this.categories = categories;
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
            if (category != null && !category.isBlank()) predicates.add(cb.equal(cb.upper(root.get("category").get("code")), category.trim().toUpperCase(Locale.ROOT)));
            if (brand != null && !brand.isBlank()) predicates.add(cb.equal(cb.lower(root.get("brand")), brand.trim().toLowerCase(Locale.ROOT)));
            if (minPrice != null) predicates.add(cb.ge(root.get("price"), minPrice));
            if (maxPrice != null) predicates.add(cb.le(root.get("price"), maxPrice));
            if (Boolean.TRUE.equals(inStock)) predicates.add(cb.greaterThan(root.get("quantity"), 0));
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        var result = products.findAll(filter, PageRequest.of(page, size, ordering.and(Sort.by("id"))));
        return new ProductPageResponse(result.getContent().stream().map(ProductResponse::from).toList(), page, size, result.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ProductResponse get(UUID id) { return ProductResponse.from(products.findByIdAndActiveTrue(id).orElseThrow(ProductService::notFound)); }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {
        String sku = request.sku().trim();
        if (products.existsBySku(sku)) throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists");
        Category category = categories.findById(request.categoryId()).orElseThrow(ProductService::categoryNotFound);
        Product product = new Product(UUID.randomUUID(), sku, request.name().trim(), request.brand().trim(),
                request.description(), request.price(), request.quantity(), request.imageUrl(), category,
                request.specifications() == null ? Map.of() : request.specifications());
        try { return ProductResponse.from(products.saveAndFlush(product)); }
        catch (DataIntegrityViolationException ex) { throw new ResponseStatusException(HttpStatus.CONFLICT, "Product could not be created", ex); }
    }

    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest r) {
        Product p = products.findForUpdate(id).orElseThrow(ProductService::notFound);
        if (r.quantity() != null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Use inventory adjustments to change stock");
        if (r.name() != null) p.setName(r.name().trim());
        if (r.brand() != null) p.setBrand(r.brand().trim());
        if (r.description() != null) p.setDescription(r.description());
        if (r.price() != null) p.setPrice(r.price());
        if (r.imageUrl() != null) p.setImageUrl(r.imageUrl());
        if (r.categoryId() != null) p.setCategory(categories.findById(r.categoryId()).orElseThrow(ProductService::categoryNotFound));
        if (r.specifications() != null) p.setSpecifications(r.specifications());
        return ProductResponse.from(p);
    }

    @Transactional
    public ProductResponse setStatus(UUID id, boolean active) {
        Product p = products.findForUpdate(id).orElseThrow(ProductService::notFound);
        p.setActive(active);
        return ProductResponse.from(p);
    }
    @Transactional
    public void delete(UUID id) {
        Product product = products.findForUpdate(id).orElseThrow(ProductService::notFound);
        try {
            products.delete(product);
            products.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Không thể xóa sản phẩm đã được sử dụng trong giỏ hàng, đơn hàng, cấu hình hoặc lịch sử kho. Hãy ngừng bán sản phẩm.", ex);
        }
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"); }
    private static ResponseStatusException categoryNotFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"); }
}
