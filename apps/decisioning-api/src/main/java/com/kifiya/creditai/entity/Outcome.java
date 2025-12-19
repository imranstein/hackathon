package com.kifiya.creditai.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * JPA entity for outcomes table.
 */
@Entity
@Table(name = "outcomes")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Outcome {
    
    @Id
    @Column(name = "outcome_id")
    private UUID outcomeId;
    
    @Column(name = "decision_id", nullable = false)
    private UUID decisionId;
    
    @Column(nullable = false)
    private String status;
    
    @Column(name = "days_late")
    private Integer daysLate;
    
    @Column(name = "observed_at", nullable = false)
    private OffsetDateTime observedAt;
    
    @Column(name = "recorded_at", nullable = false)
    private OffsetDateTime recordedAt;
    
    @PrePersist
    protected void onCreate() {
        if (recordedAt == null) {
            recordedAt = OffsetDateTime.now();
        }
    }
}
