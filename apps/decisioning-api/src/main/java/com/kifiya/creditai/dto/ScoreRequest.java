package com.kifiya.creditai.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * Request body for POST /score endpoint.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScoreRequest {
    
    @NotBlank(message = "request_id is required")
    @JsonProperty("request_id")
    private String requestId;
    
    @NotBlank(message = "customer_ref is required")
    @JsonProperty("customer_ref")
    private String customerRef;
    
    @NotBlank(message = "product_type is required")
    @JsonProperty("product_type")
    private String productType;
    
    @NotNull(message = "as_of is required")
    @JsonProperty("as_of")
    private OffsetDateTime asOf;
    
    @NotNull(message = "features is required")
    @Valid
    private FeatureSnapshotDto features;
    
    @Builder.Default
    private boolean simulation = false;
}
