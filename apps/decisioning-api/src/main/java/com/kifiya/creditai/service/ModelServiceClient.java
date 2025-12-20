package com.kifiya.creditai.service;

import com.kifiya.creditai.dto.FeatureSnapshotDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Client for calling the model-service /infer endpoint.
 */
@Service
public class ModelServiceClient {
    
    private final WebClient webClient;
    
    public ModelServiceClient(@Value("${services.model.url}") String modelServiceUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(modelServiceUrl)
                .build();
    }
    
    /**
     * Call model service to get inference result.
     */
    public InferResult infer(FeatureSnapshotDto features, OffsetDateTime asOf) {
        InferRequest request = InferRequest.builder()
                .asOf(asOf.toString())
                .features(convertToMap(features))
                .build();
        
        try {
            InferResponse response = webClient.post()
                    .uri("/infer")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(InferResponse.class)
                    .block();
            
            if (response == null) {
                throw new RuntimeException("Model service returned null response");
            }
            
            return InferResult.builder()
                    .riskScore(response.getRiskScore())
                    .confidence(response.getConfidence())
                    .topFactors(response.getTopFactors())
                    .modelVersion(response.getModelVersion())
                    .build();
            
        } catch (WebClientResponseException e) {
            throw new RuntimeException("Model service error: " + e.getResponseBodyAsString(), e);
        }
    }
    
    private Map<String, Object> convertToMap(FeatureSnapshotDto dto) {
        return Map.ofEntries(
                Map.entry("wallet_age_days", dto.getWalletAgeDays()),
                Map.entry("inflow_90d", dto.getInflow90d()),
                Map.entry("outflow_90d", dto.getOutflow90d()),
                Map.entry("inflow_volatility", dto.getInflowVolatility()),
                Map.entry("avg_balance_90d", dto.getAvgBalance90d()),
                dto.getSavingsBufferRatio() != null ? 
                        Map.entry("savings_buffer_ratio", dto.getSavingsBufferRatio()) : 
                        Map.entry("savings_buffer_ratio_null", true),
                dto.getDebtPaymentRatio() != null ? 
                        Map.entry("debt_payment_ratio", dto.getDebtPaymentRatio()) : 
                        Map.entry("debt_payment_ratio_null", true),
                dto.getRepaymentOnTimeRatio() != null ? 
                        Map.entry("repayment_on_time_ratio", dto.getRepaymentOnTimeRatio()) : 
                        Map.entry("repayment_on_time_ratio_null", true),
                dto.getEmploymentTenureMonths() != null ? 
                        Map.entry("employment_tenure_months", dto.getEmploymentTenureMonths()) : 
                        Map.entry("employment_tenure_months_null", true),
                dto.getIncomeSourcesCount() != null ? 
                        Map.entry("income_sources_count", dto.getIncomeSourcesCount()) : 
                        Map.entry("income_sources_count_null", true)
        );
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InferRequest {
        @com.fasterxml.jackson.annotation.JsonProperty("as_of")
        private String asOf;
        private Map<String, Object> features;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InferResponse {
        @com.fasterxml.jackson.annotation.JsonProperty("risk_score")
        private Double riskScore;
        private Double confidence;
        @com.fasterxml.jackson.annotation.JsonProperty("top_factors")
        private List<TopFactor> topFactors;
        @com.fasterxml.jackson.annotation.JsonProperty("model_version")
        private String modelVersion;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopFactor {
        private String feature;
        private Double contribution;
        private String description;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InferResult {
        private Double riskScore;
        private Double confidence;
        private List<TopFactor> topFactors;
        private String modelVersion;
    }
}
