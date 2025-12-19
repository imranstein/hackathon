package com.kifiya.creditai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kifiya.creditai.dto.FeatureSnapshotDto;
import com.kifiya.creditai.dto.ScoreRequest;
import com.kifiya.creditai.dto.ScoreResponse;
import com.kifiya.creditai.entity.Decision;
import com.kifiya.creditai.entity.FeatureSnapshot;
import com.kifiya.creditai.repository.DecisionRepository;
import com.kifiya.creditai.repository.FeatureSnapshotRepository;
import com.kifiya.creditai.repository.OutcomeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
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

    private static final Set<String> SUPPORTED_PRODUCT_TYPES = Set.of(
            "MICRO_LOAN",
            "BNPL",
            "BUY_NOW_PAY_LATER",
            "SME_LOAN",
            "SME_WORKING_CAPITAL",
            "SALARY_ADVANCE"
    );
    
    private final DecisionRepository decisionRepository;
    private final FeatureSnapshotRepository featureSnapshotRepository;
    private final OutcomeRepository outcomeRepository;
    private final PolicyEngine policyEngine;
    private final ModelServiceClient modelServiceClient;
    private final AIServiceClient aiServiceClient;
    private final ObjectMapper objectMapper;
    private final JdbcTemplate jdbcTemplate;
    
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

        validateProductType(request.getProductType());
        
        // Check for existing decision (idempotency)
        Optional<Decision> existingDecision = decisionRepository.findByRequestId(request.getRequestId());
        if (existingDecision.isPresent()) {
            log.info("Returning existing decision for requestId={}", request.getRequestId());
            return mapToResponse(
                    existingDecision.get(),
                    List.of(),
                    AIServiceClient.ExplainResult.builder()
                            .explanation(existingDecision.get().getExplanationText())
                            .missingEvidenceChecklist(List.of())
                            .safeImprovementTips(List.of())
                            .build()
                    ,
                    DecisionSignals.empty()
            );
        }
        
        // Call model service for inference
        ModelServiceClient.InferResult inferResult;
        boolean fallbackUsed = false;
        try {
            inferResult = modelServiceClient.infer(request.getFeatures(), request.getAsOf());
        } catch (Exception e) {
            log.error("Model service error: {}", e.getMessage());
            // Fallback to heuristic scoring if model service unavailable
            inferResult = fallbackInference(request.getFeatures());
            fallbackUsed = true;
        }
        
        // Apply policy rules with business signals and recent outcomes
        PolicyEngine.OutcomeSignal outcomeSignal = fetchRecentOutcomeSignal(request.getCustomerRef());
        PolicyEngine.TierResult tierResult = policyEngine.applyPolicy(
                inferResult.getRiskScore(),
                inferResult.getConfidence(),
                request.getFeatures(),
                request.getProductType(),
                outcomeSignal
        );
        if (fallbackUsed) {
            tierResult.getReasons().add("MODEL_FALLBACK");
        }

        DecisionSignals decisionSignals = buildDecisionSignals(
                request.getFeatures(),
                tierResult,
                inferResult
        );
        AIServiceClient.ExplainResult explainResult = generateExplanation(tierResult, inferResult.getTopFactors());
        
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
                .explanationText(explainResult.getExplanation())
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

        List<ScoreResponse.SimilarCase> similarCases = persistEmbeddingAndFindSimilar(
                decisionId,
                request.getCustomerRef(),
                request.getProductType(),
                tierResult,
                inferResult
        );

        return mapToResponse(decision, similarCases, explainResult, decisionSignals);
    }
    
    private ScoreResponse mapToResponse(
            Decision decision,
            List<ScoreResponse.SimilarCase> similarCases,
            AIServiceClient.ExplainResult explainResult,
            DecisionSignals decisionSignals
    ) {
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
                .missingEvidenceChecklist(explainResult.getMissingEvidenceChecklist())
                .safeImprovementTips(explainResult.getSafeImprovementTips())
                .riskFlags(decisionSignals.riskFlags())
                .anomalySignals(decisionSignals.anomalySignals())
                .policyConflicts(decisionSignals.policyConflicts())
                .agentSuggestions(decisionSignals.agentSuggestions())
                .similarCases(similarCases)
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
        if (dto.getBankAccountAgeDays() != null) map.put("bank_account_age_days", dto.getBankAccountAgeDays());
        if (dto.getAvgMonthlySavings() != null) map.put("avg_monthly_savings", dto.getAvgMonthlySavings());
        if (dto.getOverdraftEvents90d() != null) map.put("overdraft_events_90d", dto.getOverdraftEvents90d());
        if (dto.getCashWithdrawalRatio() != null) map.put("cash_withdrawal_ratio", dto.getCashWithdrawalRatio());
        if (dto.getSalaryInflowRatio() != null) map.put("salary_inflow_ratio", dto.getSalaryInflowRatio());
        if (dto.getMobileMoneyActiveDays90d() != null) map.put("mobile_money_active_days_90d", dto.getMobileMoneyActiveDays90d());
        return map;
    }

    private PolicyEngine.OutcomeSignal fetchRecentOutcomeSignal(String customerRef) {
        List<com.kifiya.creditai.entity.Outcome> outcomes = outcomeRepository.findRecentByCustomerRef(
                customerRef,
                org.springframework.data.domain.PageRequest.of(0, 1)
        );

        if (outcomes.isEmpty()) {
            return null;
        }

        com.kifiya.creditai.entity.Outcome outcome = outcomes.get(0);
        return PolicyEngine.OutcomeSignal.builder()
                .status(outcome.getStatus())
                .daysLate(outcome.getDaysLate())
                .observedAt(outcome.getObservedAt())
                .build();
    }

    private AIServiceClient.ExplainResult generateExplanation(
            PolicyEngine.TierResult tierResult,
            List<ModelServiceClient.TopFactor> topFactors
    ) {
        AIServiceClient.ExplainRequest request = AIServiceClient.ExplainRequest.builder()
                .tier(tierResult.getTier())
                .decision(tierResult.getDecision())
                .reasons(tierResult.getReasons())
                .topFactors(topFactors == null ? List.of() : topFactors.stream()
                        .map(tf -> new AIServiceClient.TopFactor(tf.getFeature(), tf.getContribution()))
                        .collect(Collectors.toList()))
                .policyVersion(tierResult.getPolicyVersion())
                .build();

        AIServiceClient.ExplainResult explainResult = aiServiceClient.explain(request);
        if (explainResult != null && explainResult.getExplanation() != null) {
            return explainResult;
        }

        return buildFallbackExplanation(tierResult, topFactors);
    }

    private AIServiceClient.ExplainResult buildFallbackExplanation(
            PolicyEngine.TierResult tierResult,
            List<ModelServiceClient.TopFactor> topFactors
    ) {
        String decision = tierResult.getDecision().toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder();
        builder.append("Decision is ").append(decision)
                .append(" for Tier ").append(tierResult.getTier())
                .append(" with limit ").append(tierResult.getLimitAmount())
                .append(" ").append(tierResult.getCurrency()).append(". ");

        if (!tierResult.getReasons().isEmpty()) {
            builder.append("Reasons: ").append(String.join(", ", tierResult.getReasons())).append(". ");
        }

        if (topFactors != null && !topFactors.isEmpty()) {
            String factorSummary = topFactors.stream()
                    .map(tf -> tf.getFeature() + " (" + String.format("%.2f", tf.getContribution()) + ")")
                    .collect(Collectors.joining(", "));
            builder.append("Top factors: ").append(factorSummary).append(".");
        }

        return AIServiceClient.ExplainResult.builder()
                .explanation(builder.toString())
                .missingEvidenceChecklist(List.of())
                .safeImprovementTips(List.of())
                .build();
    }

    private List<ScoreResponse.SimilarCase> persistEmbeddingAndFindSimilar(
            UUID decisionId,
            String customerRef,
            String productType,
            PolicyEngine.TierResult tierResult,
            ModelServiceClient.InferResult inferResult
    ) {
        String summary = buildSummaryText(customerRef, productType, tierResult, inferResult);
        AIServiceClient.EmbedResult embedResult = aiServiceClient.embed(summary);

        if (embedResult == null || embedResult.getEmbedding() == null) {
            return List.of();
        }

        persistCaseEmbedding(decisionId, summary, embedResult.getEmbedding(), tierResult, inferResult);

        List<AIServiceClient.SimilarCase> similar = aiServiceClient.findSimilar(
                embedResult.getEmbedding(),
                3
        );

        if (similar == null) {
            return List.of();
        }

        return similar.stream()
                .filter(item -> !decisionId.toString().equals(item.getDecisionId()))
                .map(item -> ScoreResponse.SimilarCase.builder()
                        .decisionId(item.getDecisionId())
                        .similarity(item.getSimilarity())
                        .tier(item.getTier())
                        .decision(item.getDecision())
                        .build())
                .collect(Collectors.toList());
    }

    private String buildSummaryText(
            String customerRef,
            String productType,
            PolicyEngine.TierResult tierResult,
            ModelServiceClient.InferResult inferResult
    ) {
        return "customer=" + customerRef +
                " product=" + productType +
                " tier=" + tierResult.getTier() +
                " decision=" + tierResult.getDecision() +
                " score=" + String.format("%.3f", inferResult.getRiskScore()) +
                " confidence=" + String.format("%.3f", inferResult.getConfidence());
    }

    private void persistCaseEmbedding(
            UUID decisionId,
            String summary,
            List<Double> embedding,
            PolicyEngine.TierResult tierResult,
            ModelServiceClient.InferResult inferResult
    ) {
        String vectorLiteral = toVectorLiteral(embedding);
        String metadata;
        try {
            metadata = objectMapper.writeValueAsString(Map.of(
                    "tier", tierResult.getTier(),
                    "decision", tierResult.getDecision(),
                    "score", inferResult.getRiskScore(),
                    "confidence", inferResult.getConfidence(),
                    "policy_version", tierResult.getPolicyVersion(),
                    "model_version", inferResult.getModelVersion()
            ));
        } catch (Exception e) {
            log.warn("Failed to serialize embedding metadata: {}", e.getMessage());
            metadata = "{}";
        }

        String sql = """
                INSERT INTO case_embeddings (id, decision_id, embedding, summary_text, metadata_json)
                VALUES (?, ?, ?::vector, ?, ?::jsonb)
                """;

        jdbcTemplate.update(
                sql,
                UUID.randomUUID(),
                decisionId,
                vectorLiteral,
                summary,
                metadata
        );
    }

    private String toVectorLiteral(List<Double> embedding) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < embedding.size(); i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append(String.format(Locale.ROOT, "%.6f", embedding.get(i)));
        }
        builder.append("]");
        return builder.toString();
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

    private void validateProductType(String productType) {
        if (productType == null || productType.isBlank()) {
            throw new IllegalArgumentException("product_type is required");
        }
        if (!SUPPORTED_PRODUCT_TYPES.contains(productType.trim().toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Unsupported product_type: " + productType);
        }
    }

    private DecisionSignals buildDecisionSignals(
            FeatureSnapshotDto features,
            PolicyEngine.TierResult tierResult,
            ModelServiceClient.InferResult inferResult
    ) {
        List<String> riskFlags = new ArrayList<>();
        List<String> anomalySignals = new ArrayList<>();
        List<String> policyConflicts = new ArrayList<>();

        for (String reason : tierResult.getReasons()) {
            if (Set.of(
                    "HIGH_DEBT_RATIO",
                    "LOW_REPAYMENT",
                    "NEGATIVE_CASHFLOW",
                    "HIGH_VOLATILITY",
                    "LOW_BALANCE",
                    "THIN_WALLET",
                    "NEW_BANK_ACCOUNT",
                    "HIGH_OVERDRAFTS",
                    "LOW_SAVINGS",
                    "CASH_HEAVY",
                    "LOW_SALARY_SHARE",
                    "LOW_MOBILE_MONEY_ACTIVITY",
                    "PRIOR_DEFAULT",
                    "PRIOR_LATE"
            ).contains(reason)) {
                riskFlags.add(reason);
            }
        }

        if (features.getInflow90d() != null && features.getInflow90d() > 200000) {
            anomalySignals.add("UNUSUAL_HIGH_INFLOW");
        }
        if (features.getInflowVolatility() != null && features.getInflowVolatility() > 1.2) {
            anomalySignals.add("EXTREME_VOLATILITY");
        }
        if (features.getAvgBalance90d() != null
                && features.getAvgBalance90d() < 1000
                && features.getInflow90d() != null
                && features.getInflow90d() > 50000) {
            anomalySignals.add("BALANCE_MISMATCH");
        }

        if ("APPROVE".equals(tierResult.getDecision())
                && (riskFlags.contains("HIGH_DEBT_RATIO")
                || riskFlags.contains("LOW_REPAYMENT")
                || riskFlags.contains("NEGATIVE_CASHFLOW"))) {
            policyConflicts.add("APPROVAL_WITH_HIGH_RISK_SIGNALS");
        }
        if ("REVIEW".equals(tierResult.getDecision())
                && inferResult.getConfidence() != null
                && inferResult.getConfidence() >= 0.85
                && tierResult.getTier() <= 2) {
            policyConflicts.add("REVIEW_WITH_HIGH_CONFIDENCE");
        }

        List<ScoreResponse.AgentSuggestion> suggestions = buildAgentSuggestions(tierResult, riskFlags);

        return new DecisionSignals(riskFlags, anomalySignals, policyConflicts, suggestions);
    }

    private List<ScoreResponse.AgentSuggestion> buildAgentSuggestions(
            PolicyEngine.TierResult tierResult,
            List<String> riskFlags
    ) {
        List<ScoreResponse.AgentSuggestion> suggestions = new ArrayList<>();

        if ("APPROVE".equals(tierResult.getDecision())) {
            suggestions.add(ScoreResponse.AgentSuggestion.builder()
                    .title("Fast-track approval")
                    .description("Issue terms and monitor first repayment to validate capacity.")
                    .action("APPROVE")
                    .build());
        } else if ("REJECT".equals(tierResult.getDecision())) {
            suggestions.add(ScoreResponse.AgentSuggestion.builder()
                    .title("Offer alternative product")
                    .description("Suggest a lower-limit product or savings plan to build history.")
                    .action("OFFER_ALTERNATIVE")
                    .build());
        } else {
            suggestions.add(ScoreResponse.AgentSuggestion.builder()
                    .title("Manual review required")
                    .description("Collect evidence to confirm capacity and affordability.")
                    .action("REQUEST_EVIDENCE")
                    .build());
        }

        if (riskFlags.contains("HIGH_DEBT_RATIO")) {
            suggestions.add(ScoreResponse.AgentSuggestion.builder()
                    .title("Verify debt obligations")
                    .description("Request statements for outstanding obligations and recent income.")
                    .action("VERIFY_DEBT")
                    .build());
        }
        if (riskFlags.contains("LOW_REPAYMENT")) {
            suggestions.add(ScoreResponse.AgentSuggestion.builder()
                    .title("Confirm repayment history")
                    .description("Collect proof of repayment performance over the last 12 months.")
                    .action("VERIFY_REPAYMENT")
                    .build());
        }
        if (riskFlags.contains("NEGATIVE_CASHFLOW")) {
            suggestions.add(ScoreResponse.AgentSuggestion.builder()
                    .title("Investigate cashflow")
                    .description("Check seasonal income or one-off expenses before final decision.")
                    .action("REVIEW_CASHFLOW")
                    .build());
        }

        return suggestions;
    }

    private record DecisionSignals(
            List<String> riskFlags,
            List<String> anomalySignals,
            List<String> policyConflicts,
            List<ScoreResponse.AgentSuggestion> agentSuggestions
    ) {
        private static DecisionSignals empty() {
            return new DecisionSignals(List.of(), List.of(), List.of(), List.of());
        }
    }
}
