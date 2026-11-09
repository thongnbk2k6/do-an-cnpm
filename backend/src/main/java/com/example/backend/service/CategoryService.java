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
}
