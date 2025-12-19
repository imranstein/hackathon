package com.kifiya.creditai.controller;

import com.kifiya.creditai.dto.AgentActionRequest;
import com.kifiya.creditai.dto.OutcomeRequest;
import com.kifiya.creditai.entity.AgentAction;
import com.kifiya.creditai.entity.Decision;
import com.kifiya.creditai.entity.Outcome;
import com.kifiya.creditai.repository.AgentActionRepository;
import com.kifiya.creditai.repository.DecisionRepository;
import com.kifiya.creditai.repository.OutcomeRepository;
import com.kifiya.creditai.service.PolicyEngine;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * Controller for agent actions and outcome ingestion.
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class AgentController {
    
    private final AgentActionRepository agentActionRepository;
    private final DecisionRepository decisionRepository;
    private final OutcomeRepository outcomeRepository;
    private final PolicyEngine policyEngine;
    
    // Valid reason codes (simplified - in production would load from YAML)
    private static final Set<String> VALID_REASON_CODES = Set.of(
            "VER_KYC_VERIFIED", "VER_INCOME_VERIFIED", "VER_EMPLOYMENT_VERIFIED",
            "INC_STABLE_INCOME_OVER_90D", "BNK_SAVINGS_BUFFER_CONFIRMED",
            "DQ_MISSING_BANK_STATEMENT", "DQ_MISSING_TRANSACTION_HISTORY",
            "MANUAL_REVIEW_COMPLETED", "ADDITIONAL_DOCUMENTS_RECEIVED"
    );
    
    private static final Set<String> VALID_STATUSES = Set.of("PAID", "LATE", "DEFAULT");
    
    /**
     * POST /agent/actions - Log agent action.
     */
    @PostMapping("/agent/actions")
    public ResponseEntity<?> logAgentAction(@Valid @RequestBody AgentActionRequest request) {
        String traceId = UUID.randomUUID().toString();
        
        // Validate decision exists
        UUID decisionId;
        try {
            decisionId = UUID.fromString(request.getDecisionId());
        } catch (IllegalArgumentException e) {
            return errorResponse(HttpStatus.BAD_REQUEST, traceId, 
                    "VALIDATION_ERROR", "Invalid decision_id format");
        }
        
        Optional<Decision> decisionOpt = decisionRepository.findById(decisionId);
        if (decisionOpt.isEmpty()) {
            return errorResponse(HttpStatus.NOT_FOUND, traceId,
                    "NOT_FOUND", "Decision not found: " + request.getDecisionId());
        }
        
        Decision decision = decisionOpt.get();
        
        // Validate reason codes
        for (String code : request.getReasonCodes()) {
            if (!VALID_REASON_CODES.contains(code)) {
                return errorResponse(HttpStatus.BAD_REQUEST, traceId,
                        "INVALID_REASON_CODE", "Unknown reason code: " + code);
            }
        }
        
        // Validate tier override bounds (Property 8)
        if ("OVERRIDE_TIER".equals(request.getActionType())) {
            if (request.getOverrideToTier() == null) {
                return errorResponse(HttpStatus.BAD_REQUEST, traceId,
                        "VALIDATION_ERROR", "override_to_tier required for OVERRIDE_TIER action");
            }
            
            if (!policyEngine.isValidTierOverride(decision.getTier(), request.getOverrideToTier())) {
                return errorResponse(HttpStatus.BAD_REQUEST, traceId,
                        "OVERRIDE_BOUNDS_EXCEEDED", 
                        "Tier override exceeds max_tier_delta of 1. Original: " + 
                        decision.getTier() + ", Requested: " + request.getOverrideToTier());
            }
        }
        
        // Create and save action
        AgentAction action = AgentAction.builder()
                .actionId(UUID.randomUUID())
                .decisionId(decisionId)
                .agentId(request.getAgentId())
                .actionType(request.getActionType())
                .overrideToTier(request.getOverrideToTier())
                .reasonCodes(request.getReasonCodes())
                .evidenceJson(request.getEvidence())
                .notes(request.getNotes())
                .build();
        
        agentActionRepository.save(action);

        if ("OVERRIDE_TIER".equals(request.getActionType())) {
            int overrideTier = request.getOverrideToTier();
            String updatedDecision = policyEngine.determineDecision(
                    overrideTier,
                    decision.getScore(),
                    decision.getConfidence()
            );
            int updatedLimit = policyEngine.calculateLimit(overrideTier, decision.getConfidence());

            List<String> updatedReasons = new ArrayList<>(decision.getReasonsJson());
            updatedReasons.add("AGENT_OVERRIDE");

            decision.setTier(overrideTier);
            decision.setDecision(updatedDecision);
            decision.setLimitAmount(updatedLimit);
            decision.setReasonsJson(updatedReasons);

            decisionRepository.save(decision);
        }
        
        log.info("Agent action logged: actionId={}, decisionId={}, actionType={}", 
                action.getActionId(), decisionId, request.getActionType());
        
        return ResponseEntity.ok(Map.of(
                "trace_id", traceId,
                "action_id", action.getActionId().toString(),
                "decision_id", decisionId.toString(),
                "status", "logged"
        ));
    }
    
    /**
     * POST /outcomes - Ingest repayment outcome.
     */
    @PostMapping("/outcomes")
    public ResponseEntity<?> ingestOutcome(@Valid @RequestBody OutcomeRequest request) {
        String traceId = UUID.randomUUID().toString();
        
        // Validate decision exists
        UUID decisionId;
        try {
            decisionId = UUID.fromString(request.getDecisionId());
        } catch (IllegalArgumentException e) {
            return errorResponse(HttpStatus.BAD_REQUEST, traceId,
                    "VALIDATION_ERROR", "Invalid decision_id format");
        }
        
        if (!decisionRepository.existsById(decisionId)) {
            return errorResponse(HttpStatus.NOT_FOUND, traceId,
                    "NOT_FOUND", "Decision not found: " + request.getDecisionId());
        }
        
        // Validate status
        if (!VALID_STATUSES.contains(request.getStatus())) {
            return errorResponse(HttpStatus.BAD_REQUEST, traceId,
                    "VALIDATION_ERROR", "Invalid status. Must be one of: " + VALID_STATUSES);
        }
        
        // Validate days_late for LATE status
        if ("LATE".equals(request.getStatus()) && request.getDaysLate() == null) {
            return errorResponse(HttpStatus.BAD_REQUEST, traceId,
                    "VALIDATION_ERROR", "days_late required for LATE status");
        }
        
        // Create and save outcome
        Outcome outcome = Outcome.builder()
                .outcomeId(UUID.randomUUID())
                .decisionId(decisionId)
                .status(request.getStatus())
                .daysLate(request.getDaysLate())
                .observedAt(request.getObservedAt())
                .build();
        
        outcomeRepository.save(outcome);
        
        log.info("Outcome ingested: outcomeId={}, decisionId={}, status={}", 
                outcome.getOutcomeId(), decisionId, request.getStatus());
        
        return ResponseEntity.ok(Map.of(
                "trace_id", traceId,
                "outcome_id", outcome.getOutcomeId().toString(),
                "decision_id", decisionId.toString(),
                "status", "recorded"
        ));
    }
    
    private ResponseEntity<Map<String, Object>> errorResponse(
            HttpStatus status, String traceId, String error, String message
    ) {
        return ResponseEntity.status(status).body(Map.of(
                "trace_id", traceId,
                "error", error,
                "message", message
        ));
    }
}
