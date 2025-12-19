package com.kifiya.creditai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * Request for outcome ingestion.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutcomeRequest {
    
    @NotBlank(message = "decision_id is required")
    @JsonProperty("decision_id")
    private String decisionId;
    
    @NotBlank(message = "status is required (PAID, LATE, DEFAULT)")
    private String status;
    
    @JsonProperty("days_late")
    private Integer daysLate;
    
    @NotNull(message = "observed_at is required")
    @JsonProperty("observed_at")
    private OffsetDateTime observedAt;
}
