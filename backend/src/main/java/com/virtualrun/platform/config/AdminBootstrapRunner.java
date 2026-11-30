package com.virtualrun.platform.config;

import com.virtualrun.platform.user.Role;
import com.virtualrun.platform.user.User;
import com.virtualrun.platform.user.UserRepository;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optionally provisions an initial ADMIN account when ADMIN_EMAIL and ADMIN_PASSWORD
 * environment variables are supplied, avoiding hardcoded credentials in source code.
 */
@Component
public class AdminBootstrapRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    public AdminBootstrapRunner(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin-bootstrap.email:}") String adminEmail,
            @Value("${app.admin-bootstrap.password:}") String adminPassword,
            @Value("${app.admin-bootstrap.full-name:Race Administrator}") String adminFullName
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    public void run(String... args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.info("Admin bootstrap skipped: ADMIN_EMAIL or ADMIN_PASSWORD is not configured.");
            return;
        }

        String normalizedEmail = adminEmail.trim().toLowerCase();
        Optional<User> existing = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (existing.isPresent()) {
            User account = existing.get();
            if (account.getRole() == Role.ADMIN) {
                log.info("Admin account already provisioned for {} (idempotent check passed).", normalizedEmail);
            } else {
                log.warn("Account {} already exists with role {}; admin bootstrap will not overwrite it.",
                        normalizedEmail, account.getRole());
            }
            return;
        }

        if (adminPassword.length() < 8) {
            log.warn("Admin bootstrap skipped for {}: ADMIN_PASSWORD must be at least 8 characters.", normalizedEmail);
            return;
        }

        User admin = new User();
        admin.setFullName(adminFullName.isBlank() ? "Race Administrator" : adminFullName.trim());
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        log.info("Provisioned initial ADMIN account for {}", admin.getEmail());
    }
}
