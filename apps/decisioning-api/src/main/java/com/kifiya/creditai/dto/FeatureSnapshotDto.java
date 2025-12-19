package com.kifiya.creditai.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

/**
 * Feature snapshot DTO - customer financial metrics for scoring.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FeatureSnapshotDto {

    private static final Set<String> PROHIBITED_FEATURES = Set.of(
            "gender",
            "religion",
            "ethnicity",
            "political_affiliation"
    );
    
    @NotNull(message = "wallet_age_days is required")
    @Min(value = 0, message = "wallet_age_days must be >= 0")
    @JsonProperty("wallet_age_days")
    private Integer walletAgeDays;
    
    @NotNull(message = "inflow_90d is required")
    @Min(value = 0, message = "inflow_90d must be >= 0")
    @JsonProperty("inflow_90d")
    private Double inflow90d;
    
    @NotNull(message = "outflow_90d is required")
    @Min(value = 0, message = "outflow_90d must be >= 0")
    @JsonProperty("outflow_90d")
    private Double outflow90d;
    
    @NotNull(message = "inflow_volatility is required")
    @Min(value = 0, message = "inflow_volatility must be >= 0")
    @JsonProperty("inflow_volatility")
    private Double inflowVolatility;
    
    @NotNull(message = "avg_balance_90d is required")
    @JsonProperty("avg_balance_90d")
    private Double avgBalance90d;
    
    // Optional features
    @JsonProperty("savings_buffer_ratio")
    private Double savingsBufferRatio;
    
    @JsonProperty("debt_payment_ratio")
    private Double debtPaymentRatio;
    
    @JsonProperty("repayment_on_time_ratio")
    private Double repaymentOnTimeRatio;
    
    @JsonProperty("employment_tenure_months")
    private Integer employmentTenureMonths;
    
    @JsonProperty("income_sources_count")
    private Integer incomeSourcesCount;
    
    @JsonProperty("region_code")
    private String regionCode;

    // Optional banking signals
    @JsonProperty("bank_account_age_days")
    private Integer bankAccountAgeDays;

    @JsonProperty("avg_monthly_savings")
    private Double avgMonthlySavings;

    @JsonProperty("overdraft_events_90d")
    private Integer overdraftEvents90d;

    @JsonProperty("cash_withdrawal_ratio")
    private Double cashWithdrawalRatio;

    @JsonProperty("salary_inflow_ratio")
    private Double salaryInflowRatio;

    @JsonProperty("mobile_money_active_days_90d")
    private Integer mobileMoneyActiveDays90d;

    @JsonAnySetter
    public void handleUnknownFeature(String key, Object value) {
        if (PROHIBITED_FEATURES.contains(key)) {
            throw new IllegalArgumentException("Prohibited feature cannot be used for scoring: " + key);
        }
        throw new IllegalArgumentException("Unknown feature not supported: " + key);
    }
}
