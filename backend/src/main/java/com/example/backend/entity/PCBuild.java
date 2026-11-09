package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "pc_builds")
public class PCBuild {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(length = 120)
    private String name;

    @Column(name = "target_budget")
    private Long targetBudget;

    protected PCBuild() {}

    public PCBuild(User user, String name, Long targetBudget) {
        this.id = UUID.randomUUID();
        this.user = user;
        this.name = name;
        this.targetBudget = targetBudget;
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public String getName() { return name; }
    public Long getTargetBudget() { return targetBudget; }

    public void setName(String name) { this.name = name; }
    public void setTargetBudget(Long targetBudget) { this.targetBudget = targetBudget; }
}
