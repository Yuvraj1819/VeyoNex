package com.veyonex.telemetry.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
public class MaintenanceRecommendation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long vehicleId;

    private String recommendation;

    private String reason;

    private String urgency;

    private String component;

    @Column(length = 1000)
    private String predictedIssue;

    @Column(length = 1000)
    private String recommendedAction;

    private String estimatedTimeframe;

    private Double confidence;

    private String source;

    private LocalDateTime createdAt;
}