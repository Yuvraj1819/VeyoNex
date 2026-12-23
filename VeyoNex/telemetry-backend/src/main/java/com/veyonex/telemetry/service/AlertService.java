package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.Alert;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.repository.AlertRepository;
import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class AlertService {
        private Double lastLatitude = null;
        private Double lastLongitude = null;

        private long lastMovementTime = System.currentTimeMillis();
        private final AlertRepository alertRepository;

        public AlertService(AlertRepository alertRepository) {
                this.alertRepository = alertRepository;
        }

        public void checkAlerts(Telemetry telemetry) {

                // Overspeed Alert
                if (telemetry.getSpeed() != null &&
                                telemetry.getSpeed() > 100) {

                        createAlert(
                                        telemetry.getVehicleId(),
                                        "OVERSPEED",
                                        "Vehicle speed exceeded 100 km/h");
                }

                // Engine Overheat Alert
                if (telemetry.getEngineTemp() != null &&
                                telemetry.getEngineTemp() > 110) {

                        createAlert(
                                        telemetry.getVehicleId(),
                                        "OVERHEAT",
                                        "Engine temperature exceeded 110°C");
                }

                // Low Fuel Alert
                if (telemetry.getFuelLevel() != null &&
                                telemetry.getFuelLevel() < 15) {

                        createAlert(
                                        telemetry.getVehicleId(),
                                        "LOW_FUEL",
                                        "Fuel level below 15%");
                }
                // Idle Vehicle Check

                if (lastLatitude != null
                                && lastLongitude != null) {

                        boolean vehicleMoved = Math.abs(
                                        telemetry.getLatitude()
                                                        - lastLatitude) > 0.0001
                                        ||
                                        Math.abs(
                                                        telemetry.getLongitude()
                                                                        - lastLongitude) > 0.0001;

                        if (vehicleMoved) {

                                lastMovementTime = System.currentTimeMillis();
                        }
                }

                long idleTime = System.currentTimeMillis()
                                - lastMovementTime;

                if (idleTime >= 30 * 1000) {

                        createAlert(
                                        telemetry.getVehicleId(),
                                        "IDLE_VEHICLE",
                                        "Vehicle has not moved for 15 minutes");

                        // reset timer to avoid creating alerts every request
                        lastMovementTime = System.currentTimeMillis();
                }

                lastLatitude = telemetry.getLatitude();

                lastLongitude = telemetry.getLongitude();
        }

        private void createAlert(
                        Long vehicleId,
                        String alertType,
                        String message) {

                Optional<Alert> existingAlert = alertRepository
                                .findTopByVehicleIdAndAlertTypeOrderByCreatedAtDesc(
                                                vehicleId,
                                                alertType);

                if (existingAlert.isPresent()) {

                        long secondsSinceLastAlert = Duration.between(
                                        existingAlert.get().getCreatedAt(),
                                        LocalDateTime.now())
                                        .toSeconds();

                        // Ignore duplicate alerts for 60 seconds
                        if (secondsSinceLastAlert < 60) {

                                return;
                        }
                }

                Alert alert = new Alert();

                alert.setVehicleId(vehicleId);
                alert.setAlertType(alertType);
                alert.setMessage(message);
                alert.setSource("RULE_BASED");
                alert.setCreatedAt(LocalDateTime.now());

                alertRepository.save(alert);

                System.out.println(
                                "ALERT GENERATED -> "
                                                + alertType);
        }
}
