package com.unigig.backend.config;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.unigig.backend.entity.User;
import com.unigig.backend.entity.UserRole;
import com.unigig.backend.repository.UserRepository;

/**
 * Creates the single hardcoded admin at startup. There is no public sign-up path for admins:
 * the credentials come from environment variables and nothing is committed to the repository.
 * Idempotent: if the configured email already exists, nothing is created, promoted or changed.
 */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminSeeder(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       @Value("${app.admin.email:}") String email,
                       @Value("${app.admin.password:}") String password,
                       @Value("${app.admin.full-name:UniGig Admin}") String fullName) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        String normalizedEmail = email.trim().toLowerCase();
        if (normalizedEmail.isEmpty() || password.isBlank()) {
            log.info("Admin seeding skipped: app.admin.email / app.admin.password are not configured.");
            return;
        }

        Optional<User> existing = userRepository.findByEmail(normalizedEmail);
        if (existing.isPresent()) {
            if (existing.get().getRole() != UserRole.ADMIN) {
                log.warn("Admin seeding skipped: {} already belongs to a non-admin account.", normalizedEmail);
            }
            return;
        }

        userRepository.save(User.builder()
                .fullName(fullName.trim())
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(password))
                .role(UserRole.ADMIN)
                .build());
        log.info("Admin account created for {}", normalizedEmail);
    }
}