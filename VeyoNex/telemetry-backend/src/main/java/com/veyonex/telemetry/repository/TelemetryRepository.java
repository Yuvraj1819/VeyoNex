package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.Telemetry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TelemetryRepository
        extends JpaRepository<Telemetry, Long> {

    Telemetry findTopByOrderByIdDesc();

    Telemetry findTopByVehicleIdOrderByIdDesc(
            Long vehicleId
    );

    List<Telemetry>
    findTop50ByOrderByIdDesc();
}