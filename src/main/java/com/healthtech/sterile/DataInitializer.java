package com.healthtech.sterile;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner seed(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            String checkerUsername = System.getenv("STERITRACK_CHECKER_USERNAME");
            String checkerPassword = System.getenv("STERITRACK_CHECKER_PASSWORD");

            if (checkerUsername != null && !checkerUsername.isBlank()
                    && checkerPassword != null && !checkerPassword.isBlank()) {
                checkerUsername = checkerUsername.trim();

                if (checkerPassword.length() < 12) {
                    throw new IllegalStateException("Checker password must contain at least 12 characters.");
                }

                if (users.findByUsername(checkerUsername).isEmpty()) {
                    users.save(new User(checkerUsername, encoder.encode(checkerPassword),
                            "CHECKER", "Default Checker"));
                }
            }

            String username = System.getenv("STERITRACK_ADMIN_USERNAME");
            String password = System.getenv("STERITRACK_ADMIN_PASSWORD");

            if (username == null || username.isBlank()
                    || password == null || password.isBlank()) {
                System.out.println("Admin account not initialized: configure environment variables.");
                return;
            }

            username = username.trim();

            if (password.length() < 12) {
                throw new IllegalStateException("Admin password must contain at least 12 characters.");
            }

            var existing = users.findByUsername(username);

            if (existing.isPresent()) {
                if (!"ADMIN".equals(existing.get().role)) {
                    throw new IllegalStateException("Configured Admin username belongs to a non-admin account.");
                }
                System.out.println("Admin account already exists.");
                return;
            }

            users.save(new User(username, encoder.encode(password), "ADMIN", "System Administrator"));
            System.out.println("Admin account initialized successfully.");
        };
    }
}
