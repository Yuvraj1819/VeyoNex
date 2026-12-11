package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.TripRoutePoint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TripRoutePointRepository
        extends JpaRepository<TripRoutePoint, Long> {

    List<TripRoutePoint>
    findByTripIdOrderByRecordedAtAsc(
            Long tripId
    );

    List<TripRoutePoint>
    findByVehicleIdOrderByRecordedAtAsc(
            Long vehicleId
    );
}