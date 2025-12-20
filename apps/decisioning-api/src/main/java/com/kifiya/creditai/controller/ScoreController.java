package com.kifiya.creditai.controller;

import com.kifiya.creditai.dto.ScoreRequest;
import com.kifiya.creditai.dto.ScoreResponse;
import com.kifiya.creditai.entity.Decision;
import com.kifiya.creditai.repository.DecisionRepository;
import com.kifiya.creditai.service.DecisioningService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST controller for scoring and decision endpoints.
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class ScoreController {
    
    private final DecisioningService decisioningService;
    private final DecisionRepository decisionRepository;
    
    /**
     * POST /score - Score and tier a customer.
     * Implements idempotency using request_id.
     */
    @PostMapping("/score")
    public ResponseEntity<ScoreResponse> score(@Valid @RequestBody ScoreRequest request) {
        log.info("Received score request: requestId={}", request.getRequestId());
        ScoreResponse response = decisioningService.score(request);
        return ResponseEntity.ok(response);
    }
    
    /**
     * POST /score/simulate - Run a simulation without persisting the decision.
     */
    @PostMapping("/score/simulate")
    public ResponseEntity<ScoreResponse> simulate(@Valid @RequestBody ScoreRequest request) {
        log.info("Received simulation request: requestId={}", request.getRequestId());
        ScoreResponse response = decisioningService.simulate(request);
        return ResponseEntity.ok(response);
    }
    
    /**
     * GET /decisions - List decisions with optional filters.
     */
    @GetMapping("/decisions")
    public ResponseEntity<Map<String, Object>> getDecisions(
            @RequestParam(required = false) String customerRef,
            @RequestParam(required = false) String decision,
            @RequestParam(required = false) Integer tier,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageRequest = PageRequest.of(page, size);
        Page<Decision> decisions;
        
        if (customerRef != null && decision != null) {
            decisions = decisionRepository.findByCustomerRefAndDecision(customerRef, decision, pageRequest);
        } else if (decision != null) {
            decisions = decisionRepository.findByDecision(decision, pageRequest);
        } else if (tier != null) {
            decisions = decisionRepository.findByTier(tier, pageRequest);
        } else {
            decisions = decisionRepository.findAll(pageRequest);
        }
        
        List<Map<String, Object>> items = decisions.getContent().stream()
                .map(this::mapDecisionToSummary)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(Map.of(
                "items", items,
                "page", page,
                "size", size,
                "total", decisions.getTotalElements(),
                "totalPages", decisions.getTotalPages()
        ));
    }
    
    /**
     * GET /decisions/{id} - Get a specific decision.
     */
    @GetMapping("/decisions/{id}")
    public ResponseEntity<Map<String, Object>> getDecision(@PathVariable UUID id) {
        return decisionRepository.findById(id)
                .map(d -> ResponseEntity.ok(mapDecisionToDetail(d)))
                .orElse(ResponseEntity.notFound().build());
    }
    
    /**
     * GET /review/queue - Get decisions pending review.
     */
    @GetMapping("/review/queue")
    public ResponseEntity<Map<String, Object>> getReviewQueue(
            @RequestParam(defaultValue = "20") int limit
    ) {
        List<Decision> reviewQueue = decisionRepository.findReviewQueue(PageRequest.of(0, limit));
        
        List<Map<String, Object>> items = reviewQueue.stream()
                .map(this::mapDecisionToSummary)
                .collect(Collectors.toList());
        
        return ResponseEntity.ok(Map.of(
                "items", items,
                "count", items.size()
        ));
    }
    
    private Map<String, Object> mapDecisionToSummary(Decision d) {
        return Map.of(
                "decision_id", d.getDecisionId().toString(),
                "customer_ref", d.getCustomerRef(),
                "tier", d.getTier(),
                "decision", d.getDecision(),
                "score", d.getScore(),
                "limit_amount", d.getLimitAmount(),
                "created_at", d.getCreatedAt().toString()
        );
    }
    
    private Map<String, Object> mapDecisionToDetail(Decision d) {
        return Map.ofEntries(
                Map.entry("decision_id", d.getDecisionId().toString()),
                Map.entry("customer_ref", d.getCustomerRef()),
                Map.entry("request_id", d.getRequestId()),
                Map.entry("product_type", d.getProductType()),
                Map.entry("as_of", d.getAsOf().toString()),
                Map.entry("score", d.getScore()),
                Map.entry("confidence", d.getConfidence()),
                Map.entry("tier", d.getTier()),
                Map.entry("decision", d.getDecision()),
                Map.entry("limit_amount", d.getLimitAmount()),
                Map.entry("currency", d.getCurrency()),
                Map.entry("reasons", d.getReasonsJson()),
                Map.entry("top_factors", d.getTopFactorsJson()),
                Map.entry("model_version", d.getModelVersion()),
                Map.entry("policy_version", d.getPolicyVersion()),
                Map.entry("trace_id", d.getTraceId()),
                Map.entry("created_at", d.getCreatedAt().toString())
        );
    }
}
