package com.veyonex.telemetry.entity;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Data
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long vehicleId;

    private Double totalDistance;

    private Double averageSpeed;

    private Double maxSpeed;

    private Long tripDurationSeconds;

    private Double startLatitude;
    private Double startLongitude;

    private Double endLatitude;
    private Double endLongitude;

    private Boolean active;

    private LocalDateTime startTime;

    private LocalDateTime endTime;
    private Double speedSum;

    private Integer speedCount;

    private Double previousLatitude;

    private Double previousLongitude;
}