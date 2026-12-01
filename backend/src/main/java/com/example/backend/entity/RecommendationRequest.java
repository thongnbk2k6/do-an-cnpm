package com.example.backend.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Customer Submits RecommendationRequest (1 - N, customer null với khách vãng lai); Request Produces PCBuild (1 - N). */
@Entity
@Table(name = "recommendation_requests")
public class RecommendationRequest {
    public enum Status { PENDING, NEEDS_CONFIRMATION, FALLBACK, COMPLETED, FAILED }

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Column(columnDefinition = "text")
    private String prompt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private Map<String, Object> constraints;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Status status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected RecommendationRequest() {}

    public RecommendationRequest(Customer customer, String prompt, Map<String, Object> constraints, Status status) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.prompt = prompt;
        this.constraints = constraints;
        this.status = status;
        this.createdAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public String getPrompt() { return prompt; }
    public Map<String, Object> getConstraints() { return constraints; }
    public Status getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }

    public void setConstraints(Map<String, Object> constraints) { this.constraints = constraints; }
    public void setStatus(Status status) { this.status = status; }
}
