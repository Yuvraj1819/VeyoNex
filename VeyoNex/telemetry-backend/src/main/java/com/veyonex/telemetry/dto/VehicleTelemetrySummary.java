package com.veyonex.telemetry.dto;

import java.util.Map;

/**
 * Anonymized, PII-free numeric telemetry summary sent to Gemini AI.
 * Contains no raw database IDs, driver identity fields, or exact GPS coordinates.
 */
public record VehicleTelemetrySummary(
        String vehicleRef,
        int lookbackHours,
        int sampleCount,
        double avgSpeed,
        double maxSpeed,
        double avgEngineTemp,
        double maxEngineTemp,
        double minEngineTemp,
        long overheatEvents,
        long elevatedTempEvents,
        Double avgBatteryVoltage,
        Double minBatteryVoltage,
        Double maxBatteryVoltage,
        Double batteryVoltageTrendDelta,
        Double avgOilPressure,
        Double minOilPressure,
        long lowOilPressureEvents,
        double avgFuelLevel,
        double minFuelLevel,
        double avgRpm,
        int maxRpm,
        long highRpmSpikes,
        double latestOdometer,
        double distanceInWindowKm,
        long idleSamples,
        double estimatedIdleMinutes,
        int recentTripCount,
        double recentTripDistanceKm,
        Integer driverSafetyScore,
        Integer overspeedCount,
        Integer harshBrakingCount,
        Integer rapidAccelerationCount,
        Map<String, Long> recentAlertCounts
) {
}
