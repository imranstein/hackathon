package com.kifiya.creditai.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * User entity for authentication and authorization.
 * Supports both regular users (credit applicants) and agents (credit reviewers).
 */
@Entity
@Table(name = "users")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class User {
    
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    
    @Column(nullable = false, unique = true)
    private String email;
    
    @Column(nullable = false)
    private String password;
    
    @Column(nullable = false)
    private String fullName;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;
    
    @Column(nullable = false)
    private boolean enabled;
    
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    
    private Instant lastLoginAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        if (!enabled) {
            enabled = true;
        }
    }
}
