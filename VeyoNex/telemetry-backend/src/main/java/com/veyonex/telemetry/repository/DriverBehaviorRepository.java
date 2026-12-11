package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.DriverBehavior;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DriverBehaviorRepository
        extends JpaRepository<DriverBehavior, Long> {

    Optional<DriverBehavior> findByVehicleId(Long vehicleId);
}