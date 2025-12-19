package com.kifiya.creditai.service;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

/**
 * Client for AI Service endpoints (embed, similar, explain).
 */
@Service
@Slf4j
public class AIServiceClient {
    
    private final WebClient webClient;
    
    public AIServiceClient(@Value("${services.ai.url}") String aiServiceUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(aiServiceUrl)
                .build();
    }
    
    /**
     * Create embedding for text.
     */
    public EmbedResult embed(String text) {
        try {
            EmbedResponse response = webClient.post()
                    .uri("/embed")
                    .bodyValue(new EmbedRequest(text))
                    .retrieve()
                    .bodyToMono(EmbedResponse.class)
                    .block();
            
            if (response == null || response.getEmbedding() == null) {
                log.warn("AI service returned null embedding");
                return null;
            }
            
            return EmbedResult.builder()
                    .embedding(response.getEmbedding())
                    .dimensions(response.getDimensions())
                    .build();
                    
        } catch (Exception e) {
            log.error("Embed error: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * Find similar historical cases.
     */
    public List<SimilarCase> findSimilar(List<Double> embedding, int topK) {
        try {
            SimilarResponse response = webClient.post()
                    .uri("/similar")
                    .bodyValue(new SimilarRequest(embedding, topK))
                    .retrieve()
                    .bodyToMono(SimilarResponse.class)
                    .block();
            
            if (response == null) {
                return List.of();
            }
            
            return response.getSimilarCases();
            
        } catch (Exception e) {
            log.error("Similar search error: {}", e.getMessage());
            return List.of();
        }
    }
    
    /**
     * Generate explanation for decision.
     */
    public ExplainResult explain(ExplainRequest request) {
        try {
            ExplainResponse response = webClient.post()
                    .uri("/explain")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(ExplainResponse.class)
                    .block();
            
            if (response == null) {
                return null;
            }
            
            return ExplainResult.builder()
                    .explanation(response.getExplanation())
                    .missingEvidenceChecklist(response.getMissingEvidenceChecklist())
                    .safeImprovementTips(response.getSafeImprovementTips())
                    .build();
                    
        } catch (Exception e) {
            log.error("Explain error: {}", e.getMessage());
            return null;
        }
    }
    
    // DTOs
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmbedRequest {
        private String text;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmbedResponse {
        private List<Double> embedding;
        private int dimensions;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EmbedResult {
        private List<Double> embedding;
        private int dimensions;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimilarRequest {
        private List<Double> embedding;
        private int topK;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimilarResponse {
        private List<SimilarCase> similarCases;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SimilarCase {
        private String decisionId;
        private double similarity;
        private int tier;
        private String decision;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExplainRequest {
        private int tier;
        private String decision;
        private List<String> reasons;
        private List<TopFactor> topFactors;
        private String policyVersion;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TopFactor {
        private String feature;
        private double contribution;
    }
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExplainResponse {
        private String explanation;
        private List<String> missingEvidenceChecklist;
        private List<String> safeImprovementTips;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExplainResult {
        private String explanation;
        private List<String> missingEvidenceChecklist;
        private List<String> safeImprovementTips;
    }
}
