package com.kifiya.creditai.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/**
 * JPA entity for decisions table.
 */
@Entity
@Table(name = "decisions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Decision {
    
    @Id
    @Column(name = "decision_id")
    private UUID decisionId;
    
    @Column(name = "customer_ref", nullable = false)
    private String customerRef;
    
    @Column(name = "request_id", nullable = false, unique = true)
    private String requestId;
    
    @Column(name = "product_type", nullable = false)
    private String productType;
    
    @Column(name = "as_of", nullable = false)
    private OffsetDateTime asOf;
    
    @Column(nullable = false)
    private Double score;
    
    @Column(nullable = false)
    private Double confidence;
    
    @Column(nullable = false)
    private Integer tier;
    
    @Column(nullable = false)
    private String decision;
    
    @Column(name = "limit_amount", nullable = false)
    private Integer limitAmount;
    
    @Column(nullable = false)
    private String currency;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons_json", nullable = false, columnDefinition = "jsonb")
    private List<String> reasonsJson;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "top_factors_json", nullable = false, columnDefinition = "jsonb")
    private List<TopFactorJson> topFactorsJson;
    
    @Column(name = "explanation_text")
    private String explanationText;
    
    @Column(name = "model_version", nullable = false)
    private String modelVersion;
    
    @Column(name = "policy_version", nullable = false)
    private String policyVersion;
    
    @Column(name = "trace_id", nullable = false)
    private String traceId;
    
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopFactorJson {
        private String feature;
        private Double contribution;
        private String description;
    }
}
