package com.kifiya.creditai.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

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
    
    public static final String POLICY_VERSION = "1";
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
}
