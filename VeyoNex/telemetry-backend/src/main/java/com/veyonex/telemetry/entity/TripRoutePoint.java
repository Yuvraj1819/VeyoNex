package com.veyonex.telemetry.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(
        name = "trip_route_points",
        indexes = {
                @Index(
                        name = "idx_route_trip_id",
                        columnList = "tripId"
                ),
                @Index(
                        name = "idx_route_vehicle_id",
                        columnList = "vehicleId"
                )
        }
)
public class TripRoutePoint {

    @Id
    @GeneratedValue(
            strategy = GenerationType.IDENTITY
    )
    private Long id;

    private Long tripId;

    private Long vehicleId;

    private Double latitude;

    private Double longitude;

    private Double speed;

    private LocalDateTime recordedAt;
}