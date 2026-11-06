package vn.edu.hcmut.smartpc.modules.pcbuilder.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Bảng compatibility_rule_test_case (plan §4.5, V2/V4). payload và expected_findings là JSONB,
 * đọc ghi qua RuleJsonCodec. Không có @Version vì test case không được sửa, chỉ thêm và xóa.
 */
@Entity
@Table(name = "compatibility_rule_test_case")
public class RuleTestCaseJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "rule_id", nullable = false)
    private UUID ruleId;

    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "description", length = 1000)
    private String description;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", nullable = false, columnDefinition = "jsonb")
    private String payload;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "expected_findings", nullable = false, columnDefinition = "jsonb")
    private String expectedFindings;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RuleTestCaseJpaEntity() {
    }

    public RuleTestCaseJpaEntity(UUID id, UUID ruleId, String name, String description,
                                 String payload, String expectedFindings, Instant createdAt) {
        this.id = id;
        this.ruleId = ruleId;
        this.name = name;
        this.description = description;
        this.payload = payload;
        this.expectedFindings = expectedFindings;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getRuleId() {
        return ruleId;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getPayload() {
        return payload;
    }

    public String getExpectedFindings() {
        return expectedFindings;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
