package com.veyonex.telemetry.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Telemetry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private Long vehicleId;
    private Double speed;

    private Double engineTemp;

    private Double fuelLevel;

    private Double latitude;

    private Double longitude;

    private Integer rpm;

    private Double odometer;
}
