package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.repository.TelemetryRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TelemetryService {
    private final DriverBehaviorService driverBehaviorService;
    private final TelemetryRepository repository;
    private final AlertService alertService;
    private final TripAnalyticsService tripAnalyticsService;
    private final MaintenanceService maintenanceService;

    public TelemetryService(
            TelemetryRepository repository,
            AlertService alertService,
            DriverBehaviorService driverBehaviorService,
            TripAnalyticsService tripAnalyticsService,
            MaintenanceService maintenanceService) {

        this.repository = repository;
        this.alertService = alertService;
        this.driverBehaviorService = driverBehaviorService;
        this.tripAnalyticsService = tripAnalyticsService;
        this.maintenanceService = maintenanceService;
    }

    public Telemetry save(Telemetry telemetry) {

        if (telemetry.getRecordedAt() == null) {
            telemetry.setRecordedAt(LocalDateTime.now());
        }

        Telemetry saved = repository.save(telemetry);

        alertService.checkAlerts(saved);

        driverBehaviorService.analyze(saved);

        tripAnalyticsService.analyzeTrip(saved);

        // Tier 1: Synchronous safety-critical rule checks (never calls Gemini)
        maintenanceService.evaluateInstantRules(saved);

        return saved;
    }

    public List<Telemetry> getAll() {

        return repository.findAll();
    }

    public Telemetry getLatest() {

        return repository.findTopByOrderByIdDesc();
    }

    public Telemetry getLatest(
            Long vehicleId) {
        return repository
                .findTopByVehicleIdOrderByIdDesc(
                        vehicleId);
    }
}