package com.veyonex.telemetry.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MaintenanceScheduler {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceScheduler.class);

    private final MaintenanceService maintenanceService;

    public MaintenanceScheduler(MaintenanceService maintenanceService) {
        this.maintenanceService = maintenanceService;
    }

    @Scheduled(
            initialDelayString = "${ai.maintenance.initial-delay-ms:60000}",
            fixedDelayString = "${ai.maintenance.schedule-delay-ms:900000}"
    )
    public void runPeriodicAnalysis() {
        List<Long> vehicleIds = maintenanceService.getTrackedVehicleIds();
        if (vehicleIds.isEmpty()) {
            log.debug("No vehicles found for scheduled predictive maintenance analysis");
            return;
        }

        log.info("Scheduling predictive maintenance analysis for {} vehicle(s)", vehicleIds.size());
        for (Long vehicleId : vehicleIds) {
            maintenanceService.analyzeVehicleAsync(vehicleId);
        }
    }
}
