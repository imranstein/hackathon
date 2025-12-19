package com.kifiya.creditai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kifiya.creditai.dto.FeatureSnapshotDto;
import com.kifiya.creditai.dto.ScoreRequest;
import com.kifiya.creditai.dto.ScoreResponse;
import com.kifiya.creditai.entity.Decision;
import com.kifiya.creditai.entity.FeatureSnapshot;
import com.kifiya.creditai.repository.DecisionRepository;
import com.kifiya.creditai.repository.FeatureSnapshotRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Main service for scoring and decisioning.
 * Orchestrates model service calls, policy application, and persistence.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DecisioningService {
    
    private final DecisionRepository decisionRepository;
    private final FeatureSnapshotRepository featureSnapshotRepository;
    private final PolicyEngine policyEngine;
    private final ModelServiceClient modelServiceClient;
    private final ObjectMapper objectMapper;
    
    /**
     * Process a scoring request.
     * 
     * Implements idempotency using request_id (Property 7).
     * Orchestrates: model inference → policy application → persistence.
     */
    @Transactional
    public ScoreResponse score(ScoreRequest request) {
        String traceId = UUID.randomUUID().toString();
        
        log.info("Processing score request: requestId={}, traceId={}", request.getRequestId(), traceId);
        
        // Check for existing decision (idempotency)
        Optional<Decision> existingDecision = decisionRepository.findByRequestId(request.getRequestId());
        if (existingDecision.isPresent()) {
            log.info("Returning existing decision for requestId={}", request.getRequestId());
            return mapToResponse(existingDecision.get());
        }
        
        // Call model service for inference
        ModelServiceClient.InferResult inferResult;
        try {
            inferResult = modelServiceClient.infer(request.getFeatures(), request.getAsOf());
        } catch (Exception e) {
            log.error("Model service error: {}", e.getMessage());
            // Fallback to heuristic scoring if model service unavailable
            inferResult = fallbackInference(request.getFeatures());
        }
        
        // Apply policy rules
        PolicyEngine.TierResult tierResult = policyEngine.mapScoreToTier(
                inferResult.getRiskScore(),
                inferResult.getConfidence()
        );
        
        // Create decision entity
        UUID decisionId = UUID.randomUUID();
        Decision decision = Decision.builder()
                .decisionId(decisionId)
                .customerRef(request.getCustomerRef())
                .requestId(request.getRequestId())
                .productType(request.getProductType())
                .asOf(request.getAsOf())
                .score(inferResult.getRiskScore())
                .confidence(inferResult.getConfidence())
                .tier(tierResult.getTier())
                .decision(tierResult.getDecision())
                .limitAmount(tierResult.getLimitAmount())
                .currency(tierResult.getCurrency())
                .reasonsJson(tierResult.getReasons())
                .topFactorsJson(convertTopFactors(inferResult.getTopFactors()))
                .modelVersion(inferResult.getModelVersion())
                .policyVersion(tierResult.getPolicyVersion())
                .traceId(traceId)
                .build();
        
        decisionRepository.save(decision);
        
        // Save feature snapshot
        FeatureSnapshot featureSnapshot = FeatureSnapshot.builder()
                .id(UUID.randomUUID())
                .decisionId(decisionId)
                .featuresJson(convertFeaturesToMap(request.getFeatures()))
                .build();
        
        featureSnapshotRepository.save(featureSnapshot);
        
        log.info("Decision created: decisionId={}, tier={}, decision={}", 
                decisionId, tierResult.getTier(), tierResult.getDecision());
        
        return mapToResponse(decision);
    }
    
    private ScoreResponse mapToResponse(Decision decision) {
        return ScoreResponse.builder()
                .traceId(decision.getTraceId())
                .decisionId(decision.getDecisionId().toString())
                .score(decision.getScore())
                .confidence(decision.getConfidence())
                .tier(decision.getTier())
                .decision(decision.getDecision())
                .limitAmount(decision.getLimitAmount())
                .currency(decision.getCurrency())
                .reasons(decision.getReasonsJson())
                .topFactors(decision.getTopFactorsJson().stream()
                        .map(tf -> ScoreResponse.TopFactor.builder()
                                .feature(tf.getFeature())
                                .contribution(tf.getContribution())
                                .build())
                        .collect(Collectors.toList()))
                .explanation(decision.getExplanationText())
                .modelVersion(decision.getModelVersion())
                .policyVersion(decision.getPolicyVersion())
                .build();
    }
    
    private List<Decision.TopFactorJson> convertTopFactors(List<ModelServiceClient.TopFactor> factors) {
        if (factors == null) return List.of();
        return factors.stream()
                .map(f -> Decision.TopFactorJson.builder()
                        .feature(f.getFeature())
                        .contribution(f.getContribution())
                        .build())
                .collect(Collectors.toList());
    }
    
    private Map<String, Object> convertFeaturesToMap(FeatureSnapshotDto dto) {
        Map<String, Object> map = new HashMap<>();
        map.put("wallet_age_days", dto.getWalletAgeDays());
        map.put("inflow_90d", dto.getInflow90d());
        map.put("outflow_90d", dto.getOutflow90d());
        map.put("inflow_volatility", dto.getInflowVolatility());
        map.put("avg_balance_90d", dto.getAvgBalance90d());
        if (dto.getSavingsBufferRatio() != null) map.put("savings_buffer_ratio", dto.getSavingsBufferRatio());
        if (dto.getDebtPaymentRatio() != null) map.put("debt_payment_ratio", dto.getDebtPaymentRatio());
        if (dto.getRepaymentOnTimeRatio() != null) map.put("repayment_on_time_ratio", dto.getRepaymentOnTimeRatio());
        if (dto.getEmploymentTenureMonths() != null) map.put("employment_tenure_months", dto.getEmploymentTenureMonths());
        if (dto.getIncomeSourcesCount() != null) map.put("income_sources_count", dto.getIncomeSourcesCount());
        if (dto.getRegionCode() != null) map.put("region_code", dto.getRegionCode());
        return map;
    }
    
    /**
     * Fallback inference when model service is unavailable.
     */
    private ModelServiceClient.InferResult fallbackInference(FeatureSnapshotDto features) {
        log.warn("Using fallback heuristic inference");
        
        double score = 0.5;
        
        // Simple heuristics
        if (features.getWalletAgeDays() > 365) score += 0.1;
        if (features.getInflow90d() > features.getOutflow90d() * 1.2) score += 0.15;
        if (features.getInflowVolatility() < 0.3) score += 0.1;
        if (features.getRepaymentOnTimeRatio() != null && features.getRepaymentOnTimeRatio() > 0.9) score += 0.1;
        
        score = Math.max(0.0, Math.min(1.0, score));
        double confidence = 0.5; // Low confidence for fallback
        
        return ModelServiceClient.InferResult.builder()
                .riskScore(score)
                .confidence(confidence)
                .topFactors(List.of(
                        new ModelServiceClient.TopFactor("wallet_age_days", 0.1),
                        new ModelServiceClient.TopFactor("inflow_volatility", -0.1)
                ))
                .modelVersion("fallback-1.0")
                .build();
    }
}
