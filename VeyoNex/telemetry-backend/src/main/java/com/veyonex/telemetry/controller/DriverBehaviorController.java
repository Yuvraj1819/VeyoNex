package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.DriverBehavior;
import com.veyonex.telemetry.repository.DriverBehaviorRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/driver-behavior")
public class DriverBehaviorController {

    private final DriverBehaviorRepository repository;

    public DriverBehaviorController(
            DriverBehaviorRepository repository) {

        this.repository = repository;
    }

    @GetMapping("/{vehicleId}")
    public DriverBehavior getDriverBehavior(
            @PathVariable Long vehicleId) {

        return repository
                .findByVehicleId(vehicleId)
                .orElse(null);
    }
}