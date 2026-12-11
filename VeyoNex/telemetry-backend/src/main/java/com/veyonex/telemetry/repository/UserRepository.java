package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.RegistrationStatus;
import com.veyonex.telemetry.entity.User;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository
        extends JpaRepository<User, Long> {

    Optional<User> findByUsername(
            String username
    );

    boolean existsByUsername(
            String username
    );

    boolean existsByEmail(
            String email
    );

    List<User> findByRole(
            String role
    );

    List<User>
    findByRoleAndRegistrationStatus(
            String role,
            RegistrationStatus status
    );
}