package com.veyonex.telemetry.config;

import com.veyonex.telemetry.entity.RegistrationStatus;
import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.repository.UserRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    @Bean
    CommandLineRunner createOrUpdateAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            User admin = userRepository
                    .findByUsername("admin")
                    .orElseGet(() -> {

                        User newAdmin =
                                new User();

                        newAdmin.setUsername(
                                "admin");

                        newAdmin.setPassword(
                                passwordEncoder.encode(
                                        "admin123"));

                        newAdmin.setFullName(
                                "System Administrator");

                        newAdmin.setEmail(
                                "admin@veyonex.com");

                        newAdmin.setRole(
                                "ADMIN");

                        return newAdmin;
                    });

            admin.setRole("ADMIN");

            admin.setRegistrationStatus(
                    RegistrationStatus.APPROVED);

            admin.setVehicleId(null);

            userRepository.save(admin);

            System.out.println(
                    "Admin account is approved and ready");
        };
    }
}
