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
import java.util.Map;
import java.util.UUID;

/**
 * JPA entity for agent_actions table.
 */
@Entity
@Table(name = "agent_actions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentAction {
    
    @Id
    @Column(name = "action_id")
    private UUID actionId;
    
    @Column(name = "decision_id", nullable = false)
    private UUID decisionId;
    
    @Column(name = "agent_id", nullable = false)
    private String agentId;
    
    @Column(name = "action_type", nullable = false)
    private String actionType;
    
    @Column(name = "override_to_tier")
    private Integer overrideToTier;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reason_codes", nullable = false, columnDefinition = "jsonb")
    private List<String> reasonCodes;
    
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_json", nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> evidenceJson;
    
    private String notes;
    
    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;
    
    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = OffsetDateTime.now();
        }
    }
}
