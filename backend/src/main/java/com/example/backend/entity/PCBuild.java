package com.example.backend.entity;

import jakarta.persistence.*;
import java.util.UUID;

/** PCBuild: Customer Saves (1 - N); RecommendationRequest Produces (1 - N, thuộc tính explanation). */
@Entity
@Table(name = "pc_builds")
public class PCBuild {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    /** Yêu cầu AI đã tạo ra build này; null với build tự lắp. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recommendation_request_id")
    private RecommendationRequest recommendationRequest;

    /** Thuộc tính của quan hệ Produces. */
    @Column(columnDefinition = "text")
    private String explanation;

    @Column(length = 120)
    private String name;

    @Column(name = "target_budget")
    private Long targetBudget;

    protected PCBuild() {}

    public PCBuild(Customer customer, String name, Long targetBudget) {
        this.id = UUID.randomUUID();
        this.customer = customer;
        this.name = name;
        this.targetBudget = targetBudget;
    }

    public UUID getId() { return id; }
    public Customer getCustomer() { return customer; }
    public RecommendationRequest getRecommendationRequest() { return recommendationRequest; }
    public String getExplanation() { return explanation; }
    public String getName() { return name; }
    public Long getTargetBudget() { return targetBudget; }

    public void setName(String name) { this.name = name; }
    public void setTargetBudget(Long targetBudget) { this.targetBudget = targetBudget; }

    /** Gắn build với yêu cầu AI đã sinh ra nó. */
    public void producedBy(RecommendationRequest request, String explanation) {
        this.recommendationRequest = request;
        this.explanation = explanation;
    }
}
