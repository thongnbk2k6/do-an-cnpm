package com.example.backend.dto.compatibility;
import java.util.List;
/** Danh mục và các thông số có thể dùng trong rule (dropdown của form). */
public record SpecOption(String category, String categoryName, List<Spec> specs) {
    public record Spec(String key, String valueType, String unit) {}
}
