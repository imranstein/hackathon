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
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("wallet_age_days", dto.getWalletAgeDays());
        payload.put("inflow_90d", dto.getInflow90d());
        payload.put("outflow_90d", dto.getOutflow90d());
        payload.put("inflow_volatility", dto.getInflowVolatility());
        payload.put("avg_balance_90d", dto.getAvgBalance90d());

        if (dto.getSavingsBufferRatio() != null) {
            payload.put("savings_buffer_ratio", dto.getSavingsBufferRatio());
        }
        if (dto.getDebtPaymentRatio() != null) {
            payload.put("debt_payment_ratio", dto.getDebtPaymentRatio());
        }
        if (dto.getRepaymentOnTimeRatio() != null) {
            payload.put("repayment_on_time_ratio", dto.getRepaymentOnTimeRatio());
        }
        if (dto.getEmploymentTenureMonths() != null) {
            payload.put("employment_tenure_months", dto.getEmploymentTenureMonths());
        }
        if (dto.getIncomeSourcesCount() != null) {
            payload.put("income_sources_count", dto.getIncomeSourcesCount());
        }
        if (dto.getRegionCode() != null) {
            payload.put("region_code", dto.getRegionCode());
        }
        if (dto.getBankAccountAgeDays() != null) {
            payload.put("bank_account_age_days", dto.getBankAccountAgeDays());
        }
        if (dto.getAvgMonthlySavings() != null) {
            payload.put("avg_monthly_savings", dto.getAvgMonthlySavings());
        }
        if (dto.getOverdraftEvents90d() != null) {
            payload.put("overdraft_events_90d", dto.getOverdraftEvents90d());
        }
        if (dto.getCashWithdrawalRatio() != null) {
            payload.put("cash_withdrawal_ratio", dto.getCashWithdrawalRatio());
        }
        if (dto.getSalaryInflowRatio() != null) {
            payload.put("salary_inflow_ratio", dto.getSalaryInflowRatio());
        }
        if (dto.getMobileMoneyActiveDays90d() != null) {
            payload.put("mobile_money_active_days_90d", dto.getMobileMoneyActiveDays90d());
        }

        return payload;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InferRequest {
        private String asOf;
        private Map<String, Object> features;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InferResponse {
        private Double riskScore;
        private Double confidence;
        private List<TopFactor> topFactors;
        private String modelVersion;
    }
    
    @Data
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
    public static class InferResult {
        private Double riskScore;
        private Double confidence;
        private List<TopFactor> topFactors;
        private String modelVersion;
    }
}
