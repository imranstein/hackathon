package com.kifiya.creditai.config;

import com.kifiya.creditai.entity.Role;
import com.kifiya.creditai.entity.User;
import com.kifiya.creditai.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Data Initializer - seeds demo users on application startup.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {
    
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    
    @Override
    public void run(String... args) {
        createDemoUsers();
    }
    
    private void createDemoUsers() {
        // Create demo user account
        if (!userRepository.existsByEmail("user@demo.com")) {
            User demoUser = User.builder()
                    .email("user@demo.com")
                    .password(passwordEncoder.encode("demo123"))
                    .fullName("Demo User")
                    .role(Role.USER)
                    .enabled(true)
                    .build();
            userRepository.save(demoUser);
            log.info("✅ Created demo USER account: user@demo.com / demo123");
        }
        
        // Create demo agent account
        if (!userRepository.existsByEmail("agent@demo.com")) {
            User demoAgent = User.builder()
                    .email("agent@demo.com")
                    .password(passwordEncoder.encode("demo123"))
                    .fullName("Demo Agent")
                    .role(Role.AGENT)
                    .enabled(true)
                    .build();
            userRepository.save(demoAgent);
            log.info("✅ Created demo AGENT account: agent@demo.com / demo123");
        }
    }
}
