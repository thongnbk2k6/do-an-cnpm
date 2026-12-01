package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Quy tắc tương thích; quan hệ Checks (M - N với SpecDefinition) lưu ở rule_specs.
 * parameters ví dụ: {"type":"MATCH","label":"...","left":{"category":"CPU","spec":"socket"},"right":{...}}.
 */
@Entity
@Table(name = "compatibility_rules")
public class CompatibilityRule {
    public enum Severity { INFO, WARNING, ERROR }

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> parameters;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "rule_specs",
            joinColumns = @JoinColumn(name = "rule_id"),
            inverseJoinColumns = {
                    @JoinColumn(name = "category_id", referencedColumnName = "category_id"),
                    @JoinColumn(name = "spec_key", referencedColumnName = "spec_key")
            })
    private Set<SpecDefinition> specs = new LinkedHashSet<>();

    protected CompatibilityRule() {}

    public CompatibilityRule(String name, Severity severity, Map<String, Object> parameters) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.severity = severity;
        this.parameters = parameters;
        this.active = true;
    }

    public UUID getId() { return id; }
    public String getName() { return name; }
    public Severity getSeverity() { return severity; }
    public Map<String, Object> getParameters() { return parameters; }
    public boolean isActive() { return active; }
    public Set<SpecDefinition> getSpecs() { return specs; }

    public void setSeverity(Severity severity) { this.severity = severity; }
    public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }
    public void setActive(boolean active) { this.active = active; }
}
