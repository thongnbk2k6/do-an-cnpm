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
    public CategoryService(CategoryRepository categories) { this.categories = categories; }
    public List<CategoryResponse> list() { return categories.findAll().stream().map(CategoryResponse::from).toList(); }
    public CategoryResponse create(CategoryRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (categories.existsByCode(code)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Category code already exists");
        try {
            return CategoryResponse.from(categories.saveAndFlush(new Category(UUID.randomUUID(), code, request.name().trim())));
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category code already exists", ex);
        }
    }
    @Transactional
    public CategoryResponse update(UUID id, UpdateCategoryRequest request) {
        Category category = categories.findById(id).orElseThrow(CategoryService::notFound);
        category.setName(request.name().trim());
        return CategoryResponse.from(category);
    }
    @Transactional
    public void delete(UUID id) {
        Category category = categories.findById(id).orElseThrow(CategoryService::notFound);
        try {
            categories.delete(category);
            categories.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Không thể xóa danh mục đang có sản phẩm", ex);
        }
    }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy danh mục"); }
}
