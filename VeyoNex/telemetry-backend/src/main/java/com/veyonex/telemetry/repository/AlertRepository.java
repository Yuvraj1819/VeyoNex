package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AlertRepository
        extends JpaRepository<Alert, Long> {

    Optional<Alert>
    findTopByVehicleIdAndAlertTypeOrderByCreatedAtDesc(
            Long vehicleId,
            String alertType);

    List<Alert> findTop20ByVehicleIdOrderByCreatedAtDesc(
            Long vehicleId);
}