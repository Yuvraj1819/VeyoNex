package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.repository.MaintenanceRecommendationRepository;
import com.veyonex.telemetry.service.MaintenanceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    private final MaintenanceRecommendationRepository repository;
    private final MaintenanceService maintenanceService;

    public MaintenanceController(
            MaintenanceRecommendationRepository repository,
            MaintenanceService maintenanceService) {

        this.repository = repository;
        this.maintenanceService = maintenanceService;
    }

    @GetMapping
    public List<MaintenanceRecommendation> getRecommendations() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @GetMapping("/vehicle/{vehicleId}")
    public List<MaintenanceRecommendation> getRecommendationsByVehicle(
            @PathVariable Long vehicleId) {
        return repository.findByVehicleIdOrderByCreatedAtDesc(vehicleId);
    }

    @PostMapping("/analyze/{vehicleId}")
    public ResponseEntity<MaintenanceRecommendation> analyzeVehicle(
            @PathVariable Long vehicleId) {
        return maintenanceService.analyzeVehicle(vehicleId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyzeAllVehicles() {
        List<Long> vehicleIds = maintenanceService.getTrackedVehicleIds();
        for (Long vehicleId : vehicleIds) {
            maintenanceService.analyzeVehicleAsync(vehicleId);
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of(
                "queuedVehicles", vehicleIds.size(),
                "status", "ANALYSIS_QUEUED"
        ));
    }
}
