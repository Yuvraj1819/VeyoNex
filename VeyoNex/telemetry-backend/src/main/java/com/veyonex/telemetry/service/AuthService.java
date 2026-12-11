package com.veyonex.telemetry.service;

import com.veyonex.telemetry.dto.LoginRequest;
import com.veyonex.telemetry.dto.LoginResponse;
import com.veyonex.telemetry.dto.RegisterRequest;
import com.veyonex.telemetry.entity.RegistrationStatus;
import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.repository.UserRepository;
import com.veyonex.telemetry.security.JwtUtil;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    public AuthService(
            UserRepository userRepository,
            JwtUtil jwtUtil,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.jwtUtil = jwtUtil;
        this.passwordEncoder = passwordEncoder;
    }

    public String registerDriver(
            RegisterRequest request) {

        if (userRepository.existsByUsername(
                request.getUsername())) {

            throw new RuntimeException(
                    "Username already exists");
        }

        if (userRepository.existsByEmail(
                request.getEmail())) {

            throw new RuntimeException(
                    "Email already registered");
        }

        User user = new User();

        user.setUsername(
                request.getUsername());

        user.setPassword(
                passwordEncoder.encode(
                        request.getPassword()));

        user.setFullName(
                request.getFullName());

        user.setEmail(
                request.getEmail());

        user.setLicenseNumber(
                request.getLicenseNumber());

        user.setRole("DRIVER");

        user.setRegistrationStatus(
                RegistrationStatus.PENDING);

        /*
         * Vehicle ID will be assigned
         * only after administrator approval.
         */
        user.setVehicleId(null);

        userRepository.save(user);

        return "Registration submitted successfully. "
                + "Please wait for administrator approval.";
    }

    public LoginResponse login(
            LoginRequest request) {

        User user = userRepository
                .findByUsername(
                        request.getUsername())
                .orElseThrow(
                        () -> new RuntimeException(
                                "Invalid username or password"));

        boolean passwordMatches =
                passwordEncoder.matches(
                        request.getPassword(),
                        user.getPassword());

        if (!passwordMatches) {

            throw new RuntimeException(
                    "Invalid username or password");
        }

        /*
         * Registration approval is checked
         * only for DRIVER accounts.
         */
        if ("DRIVER".equalsIgnoreCase(
                user.getRole())) {

            RegistrationStatus status =
                    user.getRegistrationStatus();

            if (status == null ||
                    status ==
                            RegistrationStatus.PENDING) {

                throw new RuntimeException(
                        "Your registration is waiting "
                                + "for administrator approval");
            }

            if (status ==
                    RegistrationStatus.REJECTED) {

                throw new RuntimeException(
                        "Your registration was rejected "
                                + "by the administrator");
            }

            if (status !=
                    RegistrationStatus.APPROVED) {

                throw new RuntimeException(
                        "Your driver account is not approved");
            }

            if (user.getVehicleId() == null) {

                throw new RuntimeException(
                        "No vehicle has been assigned "
                                + "to this driver");
            }
        }

        String token =
                jwtUtil.generateToken(
                        user.getUsername(),
                        user.getRole());

        return new LoginResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getVehicleId(),
                user.getRole());
    }
}