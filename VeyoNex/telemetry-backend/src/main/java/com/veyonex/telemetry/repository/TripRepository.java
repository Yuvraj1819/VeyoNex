package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TripRepository
        extends JpaRepository<Trip, Long> {

    Optional<Trip> findByVehicleIdAndActiveTrue(
            Long vehicleId);

    List<Trip> findTop10ByVehicleIdOrderByStartTimeDesc(
            Long vehicleId);
}
