package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.Telemetry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface TelemetryRepository
        extends JpaRepository<Telemetry, Long> {

    Telemetry findTopByOrderByIdDesc();

    Telemetry findTopByVehicleIdOrderByIdDesc(
            Long vehicleId
    );

    List<Telemetry>
    findTop50ByOrderByIdDesc();

    List<Telemetry> findByVehicleIdAndRecordedAtAfterOrderByRecordedAtDesc(
            Long vehicleId,
            LocalDateTime since
    );

    List<Telemetry> findTop200ByVehicleIdOrderByIdDesc(
            Long vehicleId
    );

    @Query("SELECT DISTINCT t.vehicleId FROM Telemetry t WHERE t.vehicleId IS NOT NULL")
    List<Long> findDistinctVehicleIds();
}