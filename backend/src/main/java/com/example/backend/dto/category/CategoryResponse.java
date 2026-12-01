package com.example.backend.dto.category;
import com.example.backend.entity.Category;
import java.util.UUID;
public record CategoryResponse(UUID id, String code, String name, boolean required) {
    public static CategoryResponse from(Category c) { return new CategoryResponse(c.getId(), c.getCode(), c.getName(), c.isRequired()); }
}
