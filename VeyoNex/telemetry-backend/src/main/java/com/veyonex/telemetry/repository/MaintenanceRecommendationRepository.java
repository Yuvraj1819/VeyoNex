package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MaintenanceRecommendationRepository
        extends JpaRepository<MaintenanceRecommendation, Long> {

    List<MaintenanceRecommendation> findAllByOrderByCreatedAtDesc();

    List<MaintenanceRecommendation> findByVehicleIdOrderByCreatedAtDesc(Long vehicleId);

    Optional<MaintenanceRecommendation> findTopByVehicleIdAndComponentAndSourceOrderByCreatedAtDesc(
            Long vehicleId,
            String component,
            String source);
}