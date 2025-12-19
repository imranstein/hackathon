package com.kifiya.creditai.service;

import net.jqwik.api.*;
import net.jqwik.api.constraints.DoubleRange;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Property-based tests for PolicyEngine using jqwik.
 * 
 * Tests validate the correctness properties specified in the design document.
 */
class PolicyEnginePropertyTest {
    
    private final PolicyEngine policyEngine = new PolicyEngine();
    
    // ========================================================================
    // Property 2: Tier Mapping Consistency
    // For any score in [0.0, 1.0], maps to exactly one tier per thresholds.
    // Validates: Requirements 2.1, 2.2, 2.3, 2.4, 2.5
    // ========================================================================
    
    @Property
    void tierMappingConsistency(@ForAll @DoubleRange(min = 0.0, max = 1.0) double score) {
        int tier = policyEngine.determineTier(score);
        
        // Tier must be in valid range
        assertThat(tier).isBetween(1, 5);
        
        // Verify correct tier based on thresholds
        if (score >= 0.85) {
            assertThat(tier).isEqualTo(1);
        } else if (score >= 0.70) {
            assertThat(tier).isEqualTo(2);
        } else if (score >= 0.55) {
            assertThat(tier).isEqualTo(3);
        } else if (score >= 0.40) {
            assertThat(tier).isEqualTo(4);
        } else {
            assertThat(tier).isEqualTo(5);
        }
    }
    
    @Test
    void tierMappingBoundaryValues() {
        // Test exact boundary values
        assertThat(policyEngine.determineTier(0.85)).isEqualTo(1);
        assertThat(policyEngine.determineTier(0.849999)).isEqualTo(2);
        assertThat(policyEngine.determineTier(0.70)).isEqualTo(2);
        assertThat(policyEngine.determineTier(0.699999)).isEqualTo(3);
        assertThat(policyEngine.determineTier(0.55)).isEqualTo(3);
        assertThat(policyEngine.determineTier(0.549999)).isEqualTo(4);
        assertThat(policyEngine.determineTier(0.40)).isEqualTo(4);
        assertThat(policyEngine.determineTier(0.399999)).isEqualTo(5);
        assertThat(policyEngine.determineTier(0.0)).isEqualTo(5);
        assertThat(policyEngine.determineTier(1.0)).isEqualTo(1);
    }
    
    // ========================================================================
    // Property 3: Tier-Decision Alignment
    // Tiers 1-2 → APPROVE, Tiers 3-4 → REVIEW, Tier 5 → REJECT
    // Validates: Requirements 2.1, 2.2, 2.3, 2.4, 2.5
    // ========================================================================
    
    @Property
    void tierDecisionAlignment(
            @ForAll @DoubleRange(min = 0.0, max = 1.0) double score,
            @ForAll @DoubleRange(min = 0.55, max = 1.0) double highConfidence
    ) {
        // With high confidence, decisions should follow tier mapping
        int tier = policyEngine.determineTier(score);
        String decision = policyEngine.determineDecision(tier, score, highConfidence);
        
        switch (tier) {
            case 1, 2 -> {
                // May be APPROVE or REVIEW (if borderline score)
                assertThat(decision).isIn("APPROVE", "REVIEW");
            }
            case 3, 4 -> assertThat(decision).isEqualTo("REVIEW");
            case 5 -> assertThat(decision).isEqualTo("REJECT");
        }
    }
    
    @Test
    void tierDecisionAlignmentExplicit() {
        // High confidence, non-borderline scores
        assertThat(policyEngine.determineDecision(1, 0.90, 0.80)).isEqualTo("APPROVE");
        assertThat(policyEngine.determineDecision(2, 0.75, 0.80)).isEqualTo("APPROVE");
        assertThat(policyEngine.determineDecision(3, 0.60, 0.80)).isEqualTo("REVIEW");
        assertThat(policyEngine.determineDecision(4, 0.45, 0.80)).isEqualTo("REVIEW");
        assertThat(policyEngine.determineDecision(5, 0.30, 0.80)).isEqualTo("REJECT");
    }
    
    // ========================================================================
    // Property 4: Limit Calculation Correctness
    // limit = base_limit[tier] * confidence_multiplier
    // Validates: Requirements 3.1, 3.2, 3.3, 3.4
    // ========================================================================
    
    @Property
    void limitCalculationCorrectness(
            @ForAll @IntRange(min = 1, max = 5) int tier,
            @ForAll @DoubleRange(min = 0.0, max = 1.0) double confidence
    ) {
        int limit = policyEngine.calculateLimit(tier, confidence);
        
        // Limit must be non-negative
        assertThat(limit).isGreaterThanOrEqualTo(0);
        
        // Verify calculation matches expected formula
        int[] baseLimits = {0, 50000, 25000, 12000, 5000, 0};
        double multiplier = policyEngine.getConfidenceMultiplier(confidence);
        int expectedLimit = (int) (baseLimits[tier] * multiplier);
        
        assertThat(limit).isEqualTo(expectedLimit);
    }
    
    @Property
    void confidenceMultiplierRanges(@ForAll @DoubleRange(min = 0.0, max = 1.0) double confidence) {
        double multiplier = policyEngine.getConfidenceMultiplier(confidence);
        
        if (confidence >= 0.80) {
            assertThat(multiplier).isEqualTo(1.2);
        } else if (confidence >= 0.65) {
            assertThat(multiplier).isEqualTo(1.0);
        } else {
            assertThat(multiplier).isEqualTo(0.8);
        }
    }
    
    @Test
    void limitCalculationExamples() {
        // Tier 1 with high confidence: 50000 * 1.2 = 60000
        assertThat(policyEngine.calculateLimit(1, 0.90)).isEqualTo(60000);
        
        // Tier 2 with mid confidence: 25000 * 1.0 = 25000
        assertThat(policyEngine.calculateLimit(2, 0.70)).isEqualTo(25000);
        
        // Tier 3 with low confidence: 12000 * 0.8 = 9600
        assertThat(policyEngine.calculateLimit(3, 0.50)).isEqualTo(9600);
        
        // Tier 5 always 0
        assertThat(policyEngine.calculateLimit(5, 0.90)).isEqualTo(0);
    }
    
    // ========================================================================
    // Property 5: Review Routing Completeness
    // LOW_CONFIDENCE if confidence < 0.55, BORDERLINE_SCORE if score in [0.45, 0.55)
    // Validates: Requirements 4.1, 4.2
    // ========================================================================
    
    @Property
    void reviewRoutingCompleteness(
            @ForAll @DoubleRange(min = 0.0, max = 1.0) double score,
            @ForAll @DoubleRange(min = 0.0, max = 1.0) double confidence
    ) {
        var reasons = policyEngine.determineReasons(score, confidence);
        
        // Check LOW_CONFIDENCE reason
        if (confidence < 0.55) {
            assertThat(reasons).contains("LOW_CONFIDENCE");
        } else {
            assertThat(reasons).doesNotContain("LOW_CONFIDENCE");
        }
        
        // Check BORDERLINE_SCORE reason
        if (score >= 0.45 && score < 0.55) {
            assertThat(reasons).contains("BORDERLINE_SCORE");
        } else {
            assertThat(reasons).doesNotContain("BORDERLINE_SCORE");
        }
    }
    
    // ========================================================================
    // Property 8: Agent Override Bounds
    // max_tier_delta = 1
    // Validates: Requirements 6.3
    // ========================================================================
    
    @Property
    void agentOverrideBounds(
            @ForAll @IntRange(min = 1, max = 5) int originalTier,
            @ForAll @IntRange(min = 1, max = 5) int overrideTier
    ) {
        boolean isValid = policyEngine.isValidTierOverride(originalTier, overrideTier);
        int delta = Math.abs(originalTier - overrideTier);
        
        if (delta <= 1) {
            assertThat(isValid).isTrue();
        } else {
            assertThat(isValid).isFalse();
        }
    }
    
    @Test
    void agentOverrideBoundsExamples() {
        // Valid overrides (delta = 0 or 1)
        assertThat(policyEngine.isValidTierOverride(3, 3)).isTrue(); // Same tier
        assertThat(policyEngine.isValidTierOverride(3, 2)).isTrue(); // One up
        assertThat(policyEngine.isValidTierOverride(3, 4)).isTrue(); // One down
        
        // Invalid overrides (delta > 1)
        assertThat(policyEngine.isValidTierOverride(3, 1)).isFalse(); // Two up
        assertThat(policyEngine.isValidTierOverride(3, 5)).isFalse(); // Two down
        assertThat(policyEngine.isValidTierOverride(1, 5)).isFalse(); // Four down
    }
    
    // ========================================================================
    // Full TierResult validation
    // ========================================================================
    
    @Property
    void fullTierResultValidation(
            @ForAll @DoubleRange(min = 0.0, max = 1.0) double score,
            @ForAll @DoubleRange(min = 0.0, max = 1.0) double confidence
    ) {
        PolicyEngine.TierResult result = policyEngine.mapScoreToTier(score, confidence);
        
        // All fields must be populated
        assertThat(result.getTier()).isBetween(1, 5);
        assertThat(result.getDecision()).isIn("APPROVE", "REVIEW", "REJECT");
        assertThat(result.getLimitAmount()).isGreaterThanOrEqualTo(0);
        assertThat(result.getCurrency()).isEqualTo("ETB");
        assertThat(result.getPolicyVersion()).isEqualTo("2");
        assertThat(result.getReasons()).isNotNull();
    }
}
