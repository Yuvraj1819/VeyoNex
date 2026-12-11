package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.service.TelemetryService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {

    private final TelemetryService service;

    public TelemetryController(
            TelemetryService service) {

        this.service = service;
    }

    @PostMapping
    public Telemetry save(
            @RequestBody Telemetry telemetry) {

        return service.save(telemetry);
    }

    @GetMapping
    public List<Telemetry> getAll() {

        return service.getAll();
    }

    @GetMapping("/latest")
    public Telemetry getLatest() {

        return service.getLatest();
    }

    @GetMapping("/latest/{vehicleId}")
    public Telemetry getLatestByVehicleId(
            @PathVariable Long vehicleId) {

        return service.getLatest(
                vehicleId);
    }
}