package com.kifiya.creditai.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * JPA entity for feature_snapshots table.
 */
@Entity
@Table(name = "feature_snapshots")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeatureSnapshot {
    
    @Id
    private UUID id;
    
    @Column(name = "decision_id", nullable = false)
    private UUID decisionId;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "features_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> featuresJson;
    
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
