package com.kifiya.creditai.service;

import com.kifiya.creditai.dto.FeatureSnapshotDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Policy Engine that maps scores to tiers, decisions, and limits.
 * 
 * Implements the policy rules from docs/policy-v1.yaml:
 * - Score thresholds: 0.85+ → Tier 1, 0.70-0.85 → Tier 2, etc.
 * - Decision mapping: Tiers 1-2 → APPROVE, Tiers 3-4 → REVIEW, Tier 5 → REJECT
 * - Limit calculation: base_limit * confidence_multiplier
 * - Review routing: LOW_CONFIDENCE if confidence < 0.55, BORDERLINE_SCORE if score in [0.45, 0.55)
 */
@Service
public class PolicyEngine {
    
    public static final String POLICY_VERSION = "2";
    public static final String CURRENCY = "ETB";
    
    // Tier thresholds (score boundaries)
    private static final double TIER_1_THRESHOLD = 0.85;
    private static final double TIER_2_THRESHOLD = 0.70;
    private static final double TIER_3_THRESHOLD = 0.55;
    private static final double TIER_4_THRESHOLD = 0.40;
    
    // Base limits by tier
    private static final int[] BASE_LIMITS = {0, 50000, 25000, 12000, 5000, 0};
    
    // Confidence thresholds for multipliers
    private static final double HIGH_CONFIDENCE_THRESHOLD = 0.80;
    private static final double MID_CONFIDENCE_THRESHOLD = 0.65;
    
    // Confidence multipliers
    private static final double HIGH_CONFIDENCE_MULTIPLIER = 1.2;
    private static final double MID_CONFIDENCE_MULTIPLIER = 1.0;
    private static final double LOW_CONFIDENCE_MULTIPLIER = 0.8;
    
    // Review routing thresholds
    private static final double LOW_CONFIDENCE_THRESHOLD = 0.55;
    private static final double BORDERLINE_SCORE_LOW = 0.45;
    private static final double BORDERLINE_SCORE_HIGH = 0.55;

    // Business signal thresholds
    private static final double HIGH_DEBT_RATIO = 0.50;
    private static final double LOW_REPAYMENT_RATIO = 0.70;
    private static final double HIGH_VOLATILITY = 0.70;
    private static final double LOW_BALANCE = 3000.0;
    private static final int THIN_WALLET_DAYS = 90;

    // Banking signal thresholds
    private static final int LOW_BANK_ACCOUNT_AGE_DAYS = 180;
    private static final int HIGH_OVERDRAFT_EVENTS = 3;
    private static final double LOW_SAVINGS_AMOUNT = 1000.0;
    private static final double CASH_HEAVY_RATIO = 0.6;
    private static final double LOW_SALARY_SHARE = 0.4;
    private static final int LOW_ACTIVITY_DAYS = 30;

    // Outcome lookback windows
    private static final int DEFAULT_LOOKBACK_DAYS = 180;
    private static final int LATE_LOOKBACK_DAYS = 90;
    
    /**
     * Map a risk score and confidence to a complete tier result.
     * 
     * @param score Risk score from model (0.0 to 1.0, higher = better)
     * @param confidence Model confidence (0.0 to 1.0)
     * @return TierResult with tier, decision, limit, currency, and reasons
     */
    public TierResult mapScoreToTier(double score, double confidence) {
        int tier = determineTier(score);
        String decision = determineDecision(tier, score, confidence);
        int limit = calculateLimit(tier, confidence);
        List<String> reasons = determineReasons(score, confidence);
        
        return TierResult.builder()
                .tier(tier)
                .decision(decision)
                .limitAmount(limit)
                .currency(CURRENCY)
                .reasons(reasons)
                .policyVersion(POLICY_VERSION)
                .build();
    }

    /**
     * Apply policy with business signals, product rules, and recent outcome context.
     */
    public TierResult applyPolicy(
            double score,
            double confidence,
            FeatureSnapshotDto features,
            String productType,
            OutcomeSignal outcomeSignal
    ) {
        TierResult base = mapScoreToTier(score, confidence);
        List<String> reasons = new ArrayList<>(base.getReasons());
        reasons.addAll(evaluateRiskSignals(features));

        int tier = base.getTier();
        String decision = base.getDecision();
        int limit = base.getLimitAmount();

        if (outcomeSignal != null) {
            if (!"PAID".equals(outcomeSignal.getStatus())) {
                reasons.add("OUTSTANDING_BALANCE");
                if ("DEFAULT".equals(outcomeSignal.getStatus())) {
                    reasons.add("PRIOR_DEFAULT");
                }
                if ("LATE".equals(outcomeSignal.getStatus())) {
                    reasons.add("PRIOR_LATE");
                }
                tier = 5;
                decision = "REJECT";
                limit = 0;
            } else if (isRecentOutcome(outcomeSignal.getObservedAt(), LATE_LOOKBACK_DAYS)
                    && "LATE".equals(outcomeSignal.getStatus())) {
                reasons.add("PRIOR_LATE");
                decision = "REVIEW";
                limit = (int) Math.round(limit * 0.5);
            }
        }

        if (tier <= 2 && requiresManualReview(reasons)) {
            decision = "REVIEW";
            reasons.add("RISK_SIGNAL_REVIEW");
        }

        limit = applyProductMultiplier(limit, productType);
        int cappedLimit = applyAffordabilityCap(limit, features);
        if (cappedLimit < limit) {
            reasons.add("AFFORDABILITY_CAP");
        }
        limit = cappedLimit;

        if ("REJECT".equals(decision)) {
            limit = 0;
        }

        return TierResult.builder()
                .tier(tier)
                .decision(decision)
                .limitAmount(limit)
                .currency(CURRENCY)
                .reasons(reasons)
                .policyVersion(POLICY_VERSION)
                .build();
    }
    
    /**
     * Determine tier from score using thresholds from policy.
     * 
     * Property 2: Tier Mapping Consistency
     * For any score in [0.0, 1.0], maps to exactly one tier.
     */
    public int determineTier(double score) {
        if (score >= TIER_1_THRESHOLD) return 1;
        if (score >= TIER_2_THRESHOLD) return 2;
        if (score >= TIER_3_THRESHOLD) return 3;
        if (score >= TIER_4_THRESHOLD) return 4;
        return 5;
    }
    
    /**
     * Determine decision based on tier and routing rules.
     * 
     * Property 3: Tier-Decision Alignment
     * Tiers 1-2 → APPROVE, Tiers 3-4 → REVIEW, Tier 5 → REJECT
     * 
     * Note: Review routing can override APPROVE to REVIEW for low confidence
     * or borderline scores, but this is handled in the reasons list.
     */
    public String determineDecision(int tier, double score, double confidence) {
        String baseDecision = switch (tier) {
            case 1, 2 -> "APPROVE";
            case 3, 4 -> "REVIEW";
            case 5 -> "REJECT";
            default -> throw new IllegalArgumentException("Invalid tier: " + tier);
        };
        
        // Override to REVIEW if routing conditions met (for Tiers 1-2)
        if (tier <= 2) {
            if (confidence < LOW_CONFIDENCE_THRESHOLD) {
                return "REVIEW";
            }
            if (score >= BORDERLINE_SCORE_LOW && score < BORDERLINE_SCORE_HIGH) {
                return "REVIEW";
            }
        }
        
        return baseDecision;
    }
    
    /**
     * Calculate credit limit based on tier and confidence.
     * 
     * Property 4: Limit Calculation Correctness
     * limit = base_limit[tier] * confidence_multiplier
     */
    public int calculateLimit(int tier, double confidence) {
        if (tier < 1 || tier > 5) {
            throw new IllegalArgumentException("Invalid tier: " + tier);
        }
        
        int baseLimit = BASE_LIMITS[tier];
        double multiplier = getConfidenceMultiplier(confidence);
        
        return (int) (baseLimit * multiplier);
    }
    
    /**
     * Get confidence multiplier based on confidence level.
     */
    public double getConfidenceMultiplier(double confidence) {
        if (confidence >= HIGH_CONFIDENCE_THRESHOLD) {
            return HIGH_CONFIDENCE_MULTIPLIER;
        } else if (confidence >= MID_CONFIDENCE_THRESHOLD) {
            return MID_CONFIDENCE_MULTIPLIER;
        } else {
            return LOW_CONFIDENCE_MULTIPLIER;
        }
    }
    
    /**
     * Determine reason codes for review routing.
     * 
     * Property 5: Review Routing Completeness
     * - LOW_CONFIDENCE if confidence < 0.55
     * - BORDERLINE_SCORE if score in [0.45, 0.55)
     */
    public List<String> determineReasons(double score, double confidence) {
        List<String> reasons = new ArrayList<>();
        
        if (confidence < LOW_CONFIDENCE_THRESHOLD) {
            reasons.add("LOW_CONFIDENCE");
        }
        
        if (score >= BORDERLINE_SCORE_LOW && score < BORDERLINE_SCORE_HIGH) {
            reasons.add("BORDERLINE_SCORE");
        }
        
        return reasons;
    }

    public List<String> evaluateRiskSignals(FeatureSnapshotDto features) {
        List<String> reasons = new ArrayList<>();

        if (features.getInflow90d() < features.getOutflow90d()) {
            reasons.add("NEGATIVE_CASHFLOW");
        }
        if (features.getDebtPaymentRatio() != null
                && features.getDebtPaymentRatio() >= HIGH_DEBT_RATIO) {
            reasons.add("HIGH_DEBT_RATIO");
        }
        if (features.getRepaymentOnTimeRatio() != null
                && features.getRepaymentOnTimeRatio() < LOW_REPAYMENT_RATIO) {
            reasons.add("LOW_REPAYMENT");
        }
        if (features.getInflowVolatility() > HIGH_VOLATILITY) {
            reasons.add("HIGH_VOLATILITY");
        }
        if (features.getAvgBalance90d() < LOW_BALANCE) {
            reasons.add("LOW_BALANCE");
        }
        if (features.getWalletAgeDays() < THIN_WALLET_DAYS) {
            reasons.add("THIN_WALLET");
        }

        if (features.getBankAccountAgeDays() != null
                && features.getBankAccountAgeDays() < LOW_BANK_ACCOUNT_AGE_DAYS) {
            reasons.add("NEW_BANK_ACCOUNT");
        }
        if (features.getOverdraftEvents90d() != null
                && features.getOverdraftEvents90d() >= HIGH_OVERDRAFT_EVENTS) {
            reasons.add("HIGH_OVERDRAFTS");
        }
        if (features.getAvgMonthlySavings() != null
                && features.getAvgMonthlySavings() < LOW_SAVINGS_AMOUNT) {
            reasons.add("LOW_SAVINGS");
        }
        if (features.getCashWithdrawalRatio() != null
                && features.getCashWithdrawalRatio() > CASH_HEAVY_RATIO) {
            reasons.add("CASH_HEAVY");
        }
        if (features.getSalaryInflowRatio() != null
                && features.getSalaryInflowRatio() < LOW_SALARY_SHARE) {
            reasons.add("LOW_SALARY_SHARE");
        }
        if (features.getMobileMoneyActiveDays90d() != null
                && features.getMobileMoneyActiveDays90d() < LOW_ACTIVITY_DAYS) {
            reasons.add("LOW_MOBILE_MONEY_ACTIVITY");
        }

        return reasons;
    }

    private boolean requiresManualReview(List<String> reasons) {
        return reasons.contains("HIGH_DEBT_RATIO")
                || reasons.contains("LOW_REPAYMENT")
                || reasons.contains("NEGATIVE_CASHFLOW");
    }

    private int applyProductMultiplier(int limit, String productType) {
        if (limit == 0 || productType == null) {
            return limit;
        }

        String normalized = productType.trim().toUpperCase(Locale.ROOT);
        double multiplier = switch (normalized) {
            case "BNPL", "BUY_NOW_PAY_LATER" -> 0.5;
            case "SME_LOAN" -> 1.5;
            case "SALARY_ADVANCE" -> 0.8;
            default -> 1.0;
        };

        return (int) Math.round(limit * multiplier);
    }

    private int applyAffordabilityCap(int limit, FeatureSnapshotDto features) {
        if (limit == 0) {
            return 0;
        }
        int inflowCap = (int) Math.round(features.getInflow90d() * 0.30);
        int balanceCap = (int) Math.round(features.getAvgBalance90d() * 3.0);
        int cap = Math.max(0, Math.min(inflowCap, balanceCap));
        return Math.min(limit, cap);
    }

    private boolean isRecentOutcome(OffsetDateTime observedAt, int windowDays) {
        if (observedAt == null) {
            return false;
        }
        long days = ChronoUnit.DAYS.between(observedAt, OffsetDateTime.now());
        return days >= 0 && days <= windowDays;
    }
    
    /**
     * Validate that an override is within bounds.
     * 
     * Property 8: Agent Override Bounds
     * max_tier_delta = 1
     */
    public boolean isValidTierOverride(int originalTier, int overrideTier) {
        return Math.abs(originalTier - overrideTier) <= 1;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TierResult {
        private int tier;
        private String decision;
        private int limitAmount;
        private String currency;
        private List<String> reasons;
        private String policyVersion;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OutcomeSignal {
        private String status;
        private Integer daysLate;
        private OffsetDateTime observedAt;
    }
}
