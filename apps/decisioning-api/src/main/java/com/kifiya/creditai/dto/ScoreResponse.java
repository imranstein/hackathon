package com.kifiya.creditai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response from POST /score endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoreResponse {
    
    @JsonProperty("trace_id")
    private String traceId;
    
    @JsonProperty("decision_id")
    private String decisionId;
    
    private Double score;
    
    private Double confidence;
    
    private Integer tier;
    
    private String decision;
    
    @JsonProperty("limit_amount")
    private Integer limitAmount;
    
    private String currency;
    
    private List<String> reasons;
    
    @JsonProperty("top_factors")
    private List<TopFactor> topFactors;
    
    private String explanation;

    @JsonProperty("missing_evidence_checklist")
    private List<String> missingEvidenceChecklist;

    @JsonProperty("safe_improvement_tips")
    private List<String> safeImprovementTips;

    @JsonProperty("risk_flags")
    private List<String> riskFlags;

    @JsonProperty("anomaly_signals")
    private List<String> anomalySignals;

    @JsonProperty("policy_conflicts")
    private List<String> policyConflicts;

    @JsonProperty("agent_suggestions")
    private List<AgentSuggestion> agentSuggestions;
    
    @JsonProperty("similar_cases")
    private List<SimilarCase> similarCases;
    
    @JsonProperty("model_version")
    private String modelVersion;
    
    @JsonProperty("policy_version")
    private String policyVersion;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopFactor {
        private String feature;
        private Double contribution;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimilarCase {
        @JsonProperty("decision_id")
        private String decisionId;
        private Double similarity;
        private Integer tier;
        private String decision;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentSuggestion {
        private String title;
        private String description;
        private String action;
    }
}
