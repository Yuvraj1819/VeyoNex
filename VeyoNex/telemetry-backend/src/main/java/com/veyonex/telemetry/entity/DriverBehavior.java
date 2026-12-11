package com.veyonex.telemetry.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class DriverBehavior {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private Long vehicleId;

    private Integer overspeedCount;

    private Integer harshBrakingCount;

    private Integer rapidAccelerationCount;

    private Integer safetyScore;
}