package com.veyonex.telemetry.service;

import com.veyonex.telemetry.dto.MaintenancePrediction;
import com.veyonex.telemetry.dto.VehicleTelemetrySummary;
import com.veyonex.telemetry.entity.Alert;
import com.veyonex.telemetry.entity.DriverBehavior;
import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.repository.AlertRepository;
import com.veyonex.telemetry.repository.DriverBehaviorRepository;
import com.veyonex.telemetry.repository.MaintenanceRecommendationRepository;
import com.veyonex.telemetry.repository.TelemetryRepository;
import com.veyonex.telemetry.repository.TripRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
public class MaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(MaintenanceService.class);

    public static final String SOURCE_RULE_BASED = "RULE_BASED";
    public static final String SOURCE_AI_PREDICTIVE = "AI_PREDICTIVE";
    public static final String SSE_EVENT_NAME = "maintenance";

    private final MaintenanceRecommendationRepository maintenanceRepository;
    private final TelemetryRepository telemetryRepository;
    private final TripRepository tripRepository;
    private final DriverBehaviorRepository driverBehaviorRepository;
    private final AlertRepository alertRepository;
    private final GeminiMaintenanceClient geminiClient;
    private final SseService sseService;
    private final int lookbackHours;
    private final long ruleCooldownSeconds;

    private final Map<Long, Double> lastBatteryVoltageByVehicle = new ConcurrentHashMap<>();

    public MaintenanceService(
            MaintenanceRecommendationRepository maintenanceRepository,
            TelemetryRepository telemetryRepository,
            TripRepository tripRepository,
            DriverBehaviorRepository driverBehaviorRepository,
            AlertRepository alertRepository,
            GeminiMaintenanceClient geminiClient,
            SseService sseService,
            @Value("${ai.maintenance.lookback-hours:72}") int lookbackHours,
            @Value("${ai.maintenance.rule-cooldown-seconds:60}") long ruleCooldownSeconds) {

        this.maintenanceRepository = maintenanceRepository;
        this.telemetryRepository = telemetryRepository;
        this.tripRepository = tripRepository;
        this.driverBehaviorRepository = driverBehaviorRepository;
        this.alertRepository = alertRepository;
        this.geminiClient = geminiClient;
        this.sseService = sseService;
        this.lookbackHours = lookbackHours;
        this.ruleCooldownSeconds = ruleCooldownSeconds;
    }

    public List<Long> getTrackedVehicleIds() {
        return telemetryRepository.findDistinctVehicleIds();
    }

    /**
     * Tier 1: Deterministic, synchronous safety-critical rule checks evaluated on
     * every incoming telemetry message. Never calls the external AI API.
     */
    public void evaluateInstantRules(Telemetry telemetry) {
        if (telemetry == null || telemetry.getVehicleId() == null) {
            return;
        }

        Long vehicleId = telemetry.getVehicleId();

        // Critical engine overheat
        if (telemetry.getEngineTemp() != null && telemetry.getEngineTemp() > 110.0) {
            persistRuleBasedIfNotRecent(vehicleId, new MaintenancePrediction(
                    "CRITICAL",
                    "Cooling System",
                    "Critical engine overheat detected (" + round(telemetry.getEngineTemp()) + "°C > 110°C).",
                    "Pull over safely, switch off the engine when appropriate, and inspect coolant level, fan, and hoses.",
                    "Immediate",
                    1.0
            ));
        }

        // Severe oil pressure loss (when sensor reading is available)
        if (telemetry.getOilPressure() != null && telemetry.getOilPressure() < 20.0) {
            persistRuleBasedIfNotRecent(vehicleId, new MaintenancePrediction(
                    "CRITICAL",
                    "Lubrication & Oil System",
                    "Severe oil pressure loss detected (" + round(telemetry.getOilPressure()) + " psi < 20 psi).",
                    "Stop the vehicle immediately to prevent engine seizure and inspect oil level and pump pressure.",
                    "Immediate",
                    1.0
            ));
        }

        // Sudden battery voltage drop or critically low voltage (when sensor reading is available)
        if (telemetry.getBatteryVoltage() != null) {
            double currentVoltage = telemetry.getBatteryVoltage();
            Double previousVoltage = lastBatteryVoltageByVehicle.put(vehicleId, currentVoltage);
            boolean suddenDrop = previousVoltage != null && (previousVoltage - currentVoltage) >= 1.5;

            if (currentVoltage < 11.8 || suddenDrop) {
                String urgency = currentVoltage < 11.0 ? "CRITICAL" : "HIGH";
                String detail = suddenDrop
                        ? "Sudden battery voltage drop detected (" + round(previousVoltage)
                                + "V → " + round(currentVoltage) + "V)."
                        : "Critically low battery voltage detected (" + round(currentVoltage) + "V < 11.8V).";

                persistRuleBasedIfNotRecent(vehicleId, new MaintenancePrediction(
                        urgency,
                        "Battery & Charging System",
                        detail,
                        "Test battery load health, alternator output, and terminal connections promptly.",
                        "Immediate",
                        0.95
                ));
            }
        }

        // High RPM spike
        if (telemetry.getRpm() != null && telemetry.getRpm() > 5000) {
            persistRuleBasedIfNotRecent(vehicleId, new MaintenancePrediction(
                    "HIGH",
                    "Engine & Powertrain",
                    "High RPM spike detected (" + telemetry.getRpm() + " RPM > 5000 RPM).",
                    "Inspect engine oil and air filter; avoid sustained redline operation.",
                    "Within 24 hours",
                    0.9
            ));
        }

        // Scheduled service mileage threshold
        if (telemetry.getOdometer() != null && telemetry.getOdometer() > 20000.0) {
            persistRuleBasedIfNotRecent(vehicleId, new MaintenancePrediction(
                    "MEDIUM",
                    "Scheduled Service",
                    "Vehicle odometer exceeded 20,000 km (" + round(telemetry.getOdometer()) + " km).",
                    "Schedule routine oil, filter, brake, and tire service inspection.",
                    "Within 2 weeks",
                    1.0
            ));
        }

        // Critical low fuel
        if (telemetry.getFuelLevel() != null && telemetry.getFuelLevel() < 15.0) {
            persistRuleBasedIfNotRecent(vehicleId, new MaintenancePrediction(
                    "MEDIUM",
                    "Fuel System",
                    "Fuel level dropped below 15% (" + round(telemetry.getFuelLevel()) + "%).",
                    "Refuel promptly to avoid stalling and excessive fuel pump heat.",
                    "Immediate",
                    1.0
            ));
        }
    }

    /**
     * Tier 2: Async wrapper for scheduled or batch fleet predictive analysis.
     */
    @Async
    public void analyzeVehicleAsync(Long vehicleId) {
        try {
            analyzeVehicle(vehicleId);
        } catch (Exception ex) {
            log.warn("Async predictive maintenance analysis failed for {}: {}",
                    anonymizeVehicleId(vehicleId), ex.getMessage());
        }
    }

    /**
     * Tier 2: Aggregates PII-free telemetry for the vehicle, calls Gemini AI, and
     * falls back cleanly to deterministic RULE_BASED evaluation on API/parse failure.
     */
    public Optional<MaintenanceRecommendation> analyzeVehicle(Long vehicleId) {
        if (vehicleId == null) {
            return Optional.empty();
        }

        Optional<VehicleTelemetrySummary> summaryOpt = buildSummary(vehicleId);
        if (summaryOpt.isEmpty()) {
            log.debug("No telemetry available for {}, skipping predictive analysis",
                    anonymizeVehicleId(vehicleId));
            return Optional.empty();
        }

        VehicleTelemetrySummary summary = summaryOpt.get();
        MaintenancePrediction prediction;
        String source;

        try {
            prediction = geminiClient.predict(summary);
            source = SOURCE_AI_PREDICTIVE;
        } catch (GeminiMaintenanceClient.GeminiApiException ex) {
            log.warn("Gemini unavailable for {}, falling back to RULE_BASED check: {}",
                    summary.vehicleRef(), ex.getMessage());
            prediction = evaluateFallbackRules(summary);
            source = SOURCE_RULE_BASED;
        }

        MaintenanceRecommendation saved = persistAndBroadcast(vehicleId, prediction, source);
        return Optional.of(saved);
    }

    static String anonymizeVehicleId(Long vehicleId) {
        return vehicleId == null ? "VEH-UNKNOWN" : "VEH-" + vehicleId;
    }

    Optional<VehicleTelemetrySummary> buildSummary(Long vehicleId) {
        LocalDateTime since = LocalDateTime.now().minusHours(lookbackHours);
        List<Telemetry> samples = telemetryRepository
                .findByVehicleIdAndRecordedAtAfterOrderByRecordedAtDesc(vehicleId, since);

        if (samples.isEmpty()) {
            samples = telemetryRepository.findTop200ByVehicleIdOrderByIdDesc(vehicleId);
        }

        if (samples.isEmpty()) {
            return Optional.empty();
        }

        List<Double> speeds = samples.stream()
                .map(Telemetry::getSpeed)
                .filter(Objects::nonNull)
                .toList();
        List<Double> temps = samples.stream()
                .map(Telemetry::getEngineTemp)
                .filter(Objects::nonNull)
                .toList();
        List<Double> fuels = samples.stream()
                .map(Telemetry::getFuelLevel)
                .filter(Objects::nonNull)
                .toList();
        List<Integer> rpms = samples.stream()
                .map(Telemetry::getRpm)
                .filter(Objects::nonNull)
                .toList();
        List<Double> odometers = samples.stream()
                .map(Telemetry::getOdometer)
                .filter(Objects::nonNull)
                .toList();
        List<Double> voltages = samples.stream()
                .map(Telemetry::getBatteryVoltage)
                .filter(Objects::nonNull)
                .toList();
        List<Double> oilPressures = samples.stream()
                .map(Telemetry::getOilPressure)
                .filter(Objects::nonNull)
                .toList();

        double avgSpeed = round(speeds.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        double maxSpeed = round(speeds.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));

        double avgTemp = round(temps.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        double maxTemp = round(temps.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));
        double minTemp = round(temps.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));
        long overheatEvents = temps.stream().filter(t -> t > 110.0).count();
        long elevatedTempEvents = temps.stream().filter(t -> t > 100.0).count();

        Double avgBatteryVoltage = voltages.isEmpty()
                ? null
                : round(voltages.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        Double minBatteryVoltage = voltages.isEmpty()
                ? null
                : round(voltages.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));
        Double maxBatteryVoltage = voltages.isEmpty()
                ? null
                : round(voltages.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));
        Double batteryVoltageTrendDelta = computeVoltageTrendDelta(samples);

        Double avgOilPressure = oilPressures.isEmpty()
                ? null
                : round(oilPressures.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        Double minOilPressure = oilPressures.isEmpty()
                ? null
                : round(oilPressures.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));
        long lowOilPressureEvents = oilPressures.stream().filter(p -> p < 20.0).count();

        double avgFuel = round(fuels.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        double minFuel = round(fuels.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));

        double avgRpm = round(rpms.stream().mapToInt(Integer::intValue).average().orElse(0.0));
        int maxRpm = rpms.stream().mapToInt(Integer::intValue).max().orElse(0);
        long highRpmSpikes = rpms.stream().filter(r -> r > 5000).count();

        double latestOdometer = round(odometers.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));
        double minOdometer = round(odometers.stream().mapToDouble(Double::doubleValue).min().orElse(0.0));
        double distanceInWindow = round(Math.max(0.0, latestOdometer - minOdometer));

        long idleSamples = samples.stream()
                .filter(s -> s.getSpeed() != null && s.getSpeed() < 2.0)
                .count();
        double estimatedIdleMinutes = estimateIdleMinutes(samples, idleSamples);

        List<Trip> recentTrips = tripRepository.findTop10ByVehicleIdOrderByStartTimeDesc(vehicleId);
        double recentTripDistance = round(recentTrips.stream()
                .map(Trip::getTotalDistance)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .sum());

        DriverBehavior behavior = driverBehaviorRepository.findByVehicleId(vehicleId).orElse(null);

        List<Alert> recentAlerts = alertRepository.findTop20ByVehicleIdOrderByCreatedAtDesc(vehicleId);
        Map<String, Long> alertCounts = recentAlerts.stream()
                .map(Alert::getAlertType)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(
                        type -> type,
                        LinkedHashMap::new,
                        Collectors.counting()
                ));

        return Optional.of(new VehicleTelemetrySummary(
                anonymizeVehicleId(vehicleId),
                lookbackHours,
                samples.size(),
                avgSpeed,
                maxSpeed,
                avgTemp,
                maxTemp,
                minTemp,
                overheatEvents,
                elevatedTempEvents,
                avgBatteryVoltage,
                minBatteryVoltage,
                maxBatteryVoltage,
                batteryVoltageTrendDelta,
                avgOilPressure,
                minOilPressure,
                lowOilPressureEvents,
                avgFuel,
                minFuel,
                avgRpm,
                maxRpm,
                highRpmSpikes,
                latestOdometer,
                distanceInWindow,
                idleSamples,
                estimatedIdleMinutes,
                recentTrips.size(),
                recentTripDistance,
                behavior != null ? behavior.getSafetyScore() : null,
                behavior != null ? behavior.getOverspeedCount() : null,
                behavior != null ? behavior.getHarshBrakingCount() : null,
                behavior != null ? behavior.getRapidAccelerationCount() : null,
                alertCounts
        ));
    }

    private Double computeVoltageTrendDelta(List<Telemetry> samples) {
        List<Telemetry> chronological = samples.stream()
                .filter(s -> s.getBatteryVoltage() != null)
                .sorted(Comparator.comparingLong(Telemetry::getId))
                .toList();
        if (chronological.size() < 2) {
            return null;
        }
        double oldest = chronological.get(0).getBatteryVoltage();
        double newest = chronological.get(chronological.size() - 1).getBatteryVoltage();
        return round(newest - oldest);
    }

    private double estimateIdleMinutes(List<Telemetry> samples, long idleSamples) {
        if (idleSamples == 0) {
            return 0.0;
        }

        List<LocalDateTime> timestamps = samples.stream()
                .map(Telemetry::getRecordedAt)
                .filter(Objects::nonNull)
                .sorted()
                .toList();

        if (timestamps.size() >= 2 && samples.size() > 1) {
            long totalSeconds = Math.max(
                    0,
                    Duration.between(timestamps.get(0), timestamps.get(timestamps.size() - 1)).toSeconds()
            );
            double avgIntervalSeconds = totalSeconds / (double) (timestamps.size() - 1);
            // Cap interval estimate to avoid inflated values after long offline gaps
            double boundedInterval = Math.min(avgIntervalSeconds, 60.0);
            return round((idleSamples * boundedInterval) / 60.0);
        }

        // Default simulator publish interval is 2 seconds
        return round((idleSamples * 2.0) / 60.0);
    }

    MaintenancePrediction evaluateFallbackRules(VehicleTelemetrySummary summary) {
        if (summary.overheatEvents() > 0 || summary.maxEngineTemp() > 110.0) {
            return new MaintenancePrediction(
                    "CRITICAL",
                    "Cooling System",
                    "Engine temperature peaked at " + summary.maxEngineTemp()
                            + "°C (" + summary.overheatEvents() + " overheat reading(s) above 110°C).",
                    "Stop driving when safe and inspect coolant level, radiator fan, thermostat, and hoses.",
                    "Immediate",
                    0.95
            );
        }

        if (summary.lowOilPressureEvents() > 0
                || (summary.minOilPressure() != null && summary.minOilPressure() < 20.0)) {
            return new MaintenancePrediction(
                    "CRITICAL",
                    "Lubrication & Oil System",
                    "Low oil pressure recorded (min " + summary.minOilPressure() + " psi).",
                    "Stop driving immediately and inspect engine oil level, leaks, and oil pump.",
                    "Immediate",
                    0.95
            );
        }

        if ((summary.minBatteryVoltage() != null && summary.minBatteryVoltage() < 11.8)
                || (summary.batteryVoltageTrendDelta() != null && summary.batteryVoltageTrendDelta() <= -1.0)) {
            return new MaintenancePrediction(
                    "HIGH",
                    "Battery & Charging System",
                    "Declining or low battery voltage detected (min " + summary.minBatteryVoltage() + "V).",
                    "Perform a battery load test and check alternator charging output.",
                    "Within 24-48 hours",
                    0.85
            );
        }

        if (summary.elevatedTempEvents() >= 3 || summary.avgEngineTemp() > 100.0) {
            return new MaintenancePrediction(
                    "HIGH",
                    "Cooling System",
                    "Sustained elevated engine temperature (avg " + summary.avgEngineTemp()
                            + "°C across " + summary.sampleCount() + " samples).",
                    "Schedule a cooling system pressure test and check coolant condition.",
                    "Within 24-48 hours",
                    0.85
            );
        }

        if (summary.highRpmSpikes() >= 3 || summary.maxRpm() > 5000) {
            return new MaintenancePrediction(
                    "HIGH",
                    "Engine & Powertrain",
                    "Frequent high-RPM spikes detected (peak " + summary.maxRpm()
                            + " RPM, " + summary.highRpmSpikes() + " spike(s) above 5000 RPM).",
                    "Inspect engine oil condition, air filter, and transmission shift points; moderate aggressive acceleration.",
                    "Within 1 week",
                    0.8
            );
        }

        if (summary.latestOdometer() > 20000.0) {
            return new MaintenancePrediction(
                    "MEDIUM",
                    "Scheduled Service",
                    "Vehicle odometer reached " + summary.latestOdometer()
                            + " km, exceeding the 20,000 km service interval.",
                    "Book routine oil change, filter replacement, brake pad check, and tire rotation.",
                    "Within 2 weeks",
                    0.95
            );
        }

        if (summary.minFuelLevel() < 15.0) {
            return new MaintenancePrediction(
                    "MEDIUM",
                    "Fuel System",
                    "Fuel level dropped to " + summary.minFuelLevel() + "% during recent operation.",
                    "Refuel promptly and avoid running near empty to protect the fuel pump.",
                    "Within 24 hours",
                    0.9
            );
        }

        if (summary.driverSafetyScore() != null && summary.driverSafetyScore() < 60) {
            return new MaintenancePrediction(
                    "MEDIUM",
                    "Brakes & Suspension",
                    "Low driver safety score (" + summary.driverSafetyScore()
                            + "/100) indicates increased braking and acceleration wear.",
                    "Inspect brake pads, rotors, and tire tread wear at next workshop visit.",
                    "Within 2 weeks",
                    0.75
            );
        }

        return new MaintenancePrediction(
                "LOW",
                "General Health",
                "Aggregated telemetry across " + summary.sampleCount()
                        + " samples shows normal operating conditions.",
                "Continue routine monitoring and follow the standard preventive maintenance schedule.",
                "At next scheduled service",
                0.8
        );
    }

    private void persistRuleBasedIfNotRecent(Long vehicleId, MaintenancePrediction prediction) {
        Optional<MaintenanceRecommendation> recent = maintenanceRepository
                .findTopByVehicleIdAndComponentAndSourceOrderByCreatedAtDesc(
                        vehicleId,
                        prediction.component(),
                        SOURCE_RULE_BASED
                );

        if (recent.isPresent() && recent.get().getCreatedAt() != null) {
            long secondsSinceLast = Duration.between(
                    recent.get().getCreatedAt(),
                    LocalDateTime.now()
            ).toSeconds();

            if (secondsSinceLast < ruleCooldownSeconds) {
                return;
            }
        }

        persistAndBroadcast(vehicleId, prediction, SOURCE_RULE_BASED);
    }

    private MaintenanceRecommendation persistAndBroadcast(
            Long vehicleId,
            MaintenancePrediction prediction,
            String source) {

        MaintenanceRecommendation entity = new MaintenanceRecommendation();
        entity.setVehicleId(vehicleId);
        entity.setUrgency(prediction.urgency());
        entity.setComponent(truncate(prediction.component(), 255));
        entity.setPredictedIssue(truncate(prediction.predictedIssue(), 1000));
        entity.setRecommendedAction(truncate(prediction.recommendedAction(), 1000));
        entity.setEstimatedTimeframe(truncate(prediction.estimatedTimeframe(), 255));
        entity.setConfidence(prediction.confidence());
        entity.setSource(source);
        // Populate legacy columns for backwards compatibility
        entity.setRecommendation(truncate(prediction.component() + ": " + prediction.recommendedAction(), 255));
        entity.setReason(truncate(prediction.urgency() + " - " + prediction.predictedIssue(), 255));
        entity.setCreatedAt(LocalDateTime.now());

        MaintenanceRecommendation saved = maintenanceRepository.save(entity);
        sseService.sendEvent(SSE_EVENT_NAME, saved);

        log.info("Maintenance suggestion saved [vehicle={}, source={}, urgency={}, component={}, confidence={}]",
                anonymizeVehicleId(vehicleId), source, saved.getUrgency(), saved.getComponent(), saved.getConfidence());

        return saved;
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength - 3) + "...";
    }
}
