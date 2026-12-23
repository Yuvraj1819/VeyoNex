package com.veyonex.telemetry.dto;

public record MaintenancePrediction(
        String urgency,
        String component,
        String predictedIssue,
        String recommendedAction,
        String estimatedTimeframe,
        Double confidence
) {
}
