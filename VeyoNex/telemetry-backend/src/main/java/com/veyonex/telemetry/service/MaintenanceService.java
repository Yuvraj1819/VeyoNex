package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.repository.MaintenanceRecommendationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class MaintenanceService {

    private final MaintenanceRecommendationRepository repository;

    public MaintenanceService(
            MaintenanceRecommendationRepository repository) {

        this.repository = repository;
    }

    public void analyze(Telemetry telemetry) {

        if (telemetry.getEngineTemp() > 110) {

            createRecommendation(
                    telemetry.getVehicleId(),
                    "Cooling System Inspection",
                    "Engine temperature consistently high");
        }

        if (telemetry.getOdometer() > 20000) {

            createRecommendation(
                    telemetry.getVehicleId(),
                    "Scheduled Service",
                    "Vehicle mileage exceeded service threshold");
        }

        if (telemetry.getRpm() > 5000) {

            createRecommendation(
                    telemetry.getVehicleId(),
                    "Engine Checkup",
                    "High RPM usage detected");
        }
    }

    private void createRecommendation(
            Long vehicleId,
            String recommendation,
            String reason) {

        MaintenanceRecommendation maintenance =
                new MaintenanceRecommendation();

        maintenance.setVehicleId(vehicleId);
        maintenance.setRecommendation(recommendation);
        maintenance.setReason(reason);
        maintenance.setCreatedAt(LocalDateTime.now());

        repository.save(maintenance);
    }
}