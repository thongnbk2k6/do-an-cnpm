package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "categories")
public class Category {
    @Id private UUID id;
    @Column(nullable = false, unique = true, length = 40) private String code;
    @Column(nullable = false, length = 120) private String name;
    /** Build hoàn chỉnh cần có loại linh kiện này; chỉ dùng để thông báo, không chặn mua. */
    @Column(name = "is_required", nullable = false) private boolean required;

    protected Category() {}
    public Category(UUID id, String code, String name) {
        this(id, code, name, false);
    }
    public Category(UUID id, String code, String name, boolean required) {
        this.id = id; this.code = code; this.name = name; this.required = required;
    }
    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isRequired() { return required; }
    public void setName(String name) { this.name = name; }
    public void setRequired(boolean required) { this.required = required; }
}
