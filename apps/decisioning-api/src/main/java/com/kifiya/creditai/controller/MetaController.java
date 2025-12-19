package com.kifiya.creditai.controller;

import com.kifiya.creditai.service.PolicyEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Metadata and health endpoints.
 */
@RestController
@RequiredArgsConstructor
public class MetaController {
    
    @Value("${app.version}")
    private String appVersion;
    
    @Value("${app.git-sha}")
    private String gitSha;
    
    @Value("${app.built-at}")
    private String builtAt;
    
    /**
     * GET /meta - Service metadata.
     */
    @GetMapping("/meta")
    public ResponseEntity<Map<String, Object>> getMeta() {
        return ResponseEntity.ok(Map.of(
                "service", "decisioning-api",
                "version", appVersion,
                "policy_version", PolicyEngine.POLICY_VERSION,
                "model_version", "1.0.0",
                "build_info", Map.of(
                        "git_sha", gitSha,
                        "built_at", builtAt
                )
        ));
    }
    
    /**
     * GET /health - Health check.
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "healthy",
                "timestamp", Instant.now().toString()
        ));
    }
}
