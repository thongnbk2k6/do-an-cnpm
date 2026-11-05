package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Ánh xạ bảng {@code compatibility_rule} trong tầng persistence.
 *
 * <p>Các cột {@code name} và {@code description} do migration seed đồng bộ với metadata trong
 * code nên không được ánh xạ tại đây.
 */
@Entity
@Table(name = "compatibility_rule")
public class RuleConfigJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "rule_code", unique = true, length = 64)
    private String ruleCode;

    @Column(name = "severity", nullable = false, length = 10)
    private String severity;

    /** Các tham số của rule, được lưu dưới dạng JSON object trong PostgreSQL. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "parameters", nullable = false, columnDefinition = "jsonb")
    private Map<String, Long> parameters;

    @Column(name = "message_template", length = 500)
    private String messageTemplate;

    @Column(name = "suggested_action", length = 500)
    private String suggestedAction;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RuleConfigJpaEntity() {
        // Constructor được JPA sử dụng.
    }

    public UUID getId() {
        return id;
    }

    public String getRuleCode() {
        return ruleCode;
    }

    public String getSeverity() {
        return severity;
    }

    public Map<String, Long> getParameters() {
        return parameters;
    }

    public String getMessageTemplate() {
        return messageTemplate;
    }

    public String getSuggestedAction() {
        return suggestedAction;
    }

    public boolean isActive() {
        return active;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    void applyChanges(String severity, boolean active, Map<String, Long> parameters,
                      String messageTemplate, String suggestedAction, Instant updatedAt) {
        this.severity = severity;
        this.active = active;
        this.parameters = parameters;
        this.messageTemplate = messageTemplate;
        this.suggestedAction = suggestedAction;
        this.updatedAt = updatedAt;
    }
}
