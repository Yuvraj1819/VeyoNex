package com.veyonex.telemetry;

import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.repository.UserRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.context.annotation.Bean;

import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
public class TelemetryBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                TelemetryBackendApplication.class,
                args);
    }

    @Bean
    CommandLineRunner createAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            if (userRepository
                    .findByUsername("admin")
                    .isEmpty()) {

                User admin = new User();

                admin.setUsername("admin");

                admin.setPassword(
                        passwordEncoder.encode(
                                "admin123"));

                admin.setRole("ADMIN");

                admin.setFullName(
                        "System Admin");

                userRepository.save(admin);

                System.out.println(
                        "Admin user created");
            }
        };
    }
}