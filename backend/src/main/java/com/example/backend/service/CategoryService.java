package com.example.backend.service;
import com.example.backend.dto.category.*;
import com.example.backend.entity.Category;
import com.example.backend.repository.CategoryRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {
    private final CategoryRepository categories;
    private final AuditService audit;
    public CategoryService(CategoryRepository categories, AuditService audit) { this.categories = categories; this.audit = audit; }
    public List<CategoryResponse> list() { return categories.findAll().stream().map(CategoryResponse::from).toList(); }
    public CategoryResponse create(CategoryRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (categories.existsByCode(code)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Category code already exists");
        try {
            Category saved = categories.saveAndFlush(new Category(UUID.randomUUID(), code, request.name().trim()));
            audit.record("CATEGORY_CREATED", "CATEGORY", saved.getId(), code + " · " + saved.getName());
            return CategoryResponse.from(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category code already exists", ex);
        }
    }
    @Transactional
    public CategoryResponse update(UUID id, UpdateCategoryRequest request) {
        Category category = categories.findById(id).orElseThrow(CategoryService::notFound);
        String old = category.getName();
        category.setName(request.name().trim());
        if (!old.equals(category.getName()))
            audit.record("CATEGORY_RENAMED", "CATEGORY", id, category.getCode() + ": " + old + " → " + category.getName());
        return CategoryResponse.from(category);
    }
    @Transactional
    public void delete(UUID id) {
        Category category = categories.findById(id).orElseThrow(CategoryService::notFound);
        try {
            categories.delete(category);
            categories.flush();
            audit.record("CATEGORY_DELETED", "CATEGORY", id, category.getCode());
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể xóa danh mục đang có sản phẩm", ex);
        }
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"); }
}
