package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "combos")
public class Combo {
    @Id
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "use_case", nullable = false, length = 40)
    private String useCase;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    protected Combo() {}

    public Combo(String name, String description, String useCase) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.description = description;
        this.useCase = useCase;
        this.active = true;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getUseCase() { return useCase; }
    public boolean isActive() { return active; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setUseCase(String useCase) { this.useCase = useCase; }
    public void setActive(boolean active) { this.active = active; }
}
