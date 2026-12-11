package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.repository.MaintenanceRecommendationRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
public class MaintenanceController {

    private final MaintenanceRecommendationRepository repository;

    public MaintenanceController(
            MaintenanceRecommendationRepository repository) {

        this.repository = repository;
    }

    @GetMapping
    public List<MaintenanceRecommendation>
    getRecommendations() {

        return repository.findAll();
    }
}