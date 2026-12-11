package com.veyonex.telemetry.repository;

import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaintenanceRecommendationRepository
        extends JpaRepository<MaintenanceRecommendation, Long> {
}