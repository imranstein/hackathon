package com.kifiya.creditai.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Global exception handler for REST API.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(MethodArgumentNotValidException ex) {
        String traceId = UUID.randomUUID().toString();
        
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        
        log.warn("Validation error: traceId={}, message={}", traceId, message);
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "trace_id", traceId,
                "error", "VALIDATION_ERROR",
                "message", message
        ));
    }
    
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        String traceId = UUID.randomUUID().toString();
        
        log.warn("Illegal argument: traceId={}, message={}", traceId, ex.getMessage());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "trace_id", traceId,
                "error", "VALIDATION_ERROR",
                "message", ex.getMessage()
        ));
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericError(Exception ex) {
        String traceId = UUID.randomUUID().toString();
        
        log.error("Unexpected error: traceId={}", traceId, ex);
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "trace_id", traceId,
                "error", "INTERNAL_ERROR",
                "message", "An unexpected error occurred"
        ));
    }
}
