package com.veyonex.telemetry.config;

import com.veyonex.telemetry.entity.RegistrationStatus;
import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.repository.UserRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);

    @Bean
    @Order(1)
    CommandLineRunner createOrUpdateAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.username:admin}") String adminUsername,
            @Value("${app.admin.password:admin123}") String adminPassword,
            @Value("${app.admin.email:admin@veyonex.com}") String adminEmail) {

        return args -> {
            var existing = userRepository.findByUsername(adminUsername);

            if (existing.isEmpty()) {
                User newAdmin = new User();
                newAdmin.setUsername(adminUsername);
                newAdmin.setPassword(passwordEncoder.encode(adminPassword));
                newAdmin.setFullName("System Administrator");
                newAdmin.setEmail(adminEmail);
                newAdmin.setRole("ADMIN");
                newAdmin.setRegistrationStatus(RegistrationStatus.APPROVED);
                newAdmin.setVehicleId(null);

                userRepository.save(newAdmin);
                log.info("Default admin user '{}' created with status APPROVED", adminUsername);
                return;
            }

            User admin = existing.get();
            boolean changed = false;

            if (!"ADMIN".equals(admin.getRole())) {
                admin.setRole("ADMIN");
                changed = true;
            }
            if (admin.getRegistrationStatus() != RegistrationStatus.APPROVED) {
                admin.setRegistrationStatus(RegistrationStatus.APPROVED);
                changed = true;
            }

            if (changed) {
                userRepository.save(admin);
                log.info("Existing admin user '{}' updated to ADMIN/APPROVED", adminUsername);
            } else {
                log.debug("Admin user '{}' already exists and is approved", adminUsername);
            }
        };
    }
}
