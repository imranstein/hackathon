package com.kifiya.creditai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Request for agent action.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentActionRequest {
    
    @NotBlank(message = "decision_id is required")
    @JsonProperty("decision_id")
    private String decisionId;
    
    @NotBlank(message = "agent_id is required")
    @JsonProperty("agent_id")
    private String agentId;
    
    @NotBlank(message = "action_type is required")
    @JsonProperty("action_type")
    private String actionType;
    
    @JsonProperty("override_to_tier")
    private Integer overrideToTier;
    
    @NotEmpty(message = "reason_codes is required")
    @JsonProperty("reason_codes")
    private List<String> reasonCodes;
    
    @NotNull(message = "evidence is required")
    private Map<String, Object> evidence;
    
    private String notes;
    
    @JsonProperty("trigger_rescore")
    private Boolean triggerRescore;
}
