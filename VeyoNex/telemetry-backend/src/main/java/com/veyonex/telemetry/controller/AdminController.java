package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.dto.AdminDriverResponse;
import com.veyonex.telemetry.entity.Alert;
import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.service.AdminService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "http://localhost:5173")
public class AdminController {

    private final AdminService adminService;

    public AdminController(
            AdminService adminService) {

        this.adminService = adminService;
    }

    @GetMapping("/drivers")
    public List<AdminDriverResponse> getDrivers() {

        return adminService.getDrivers();
    }

    @GetMapping("/vehicles")
    public List<Telemetry> getVehicles() {

        return adminService
                .getLatestVehicleTelemetry();
    }

    @GetMapping("/trips")
    public List<Trip> getTrips() {

        return adminService.getTrips();
    }

    @GetMapping("/alerts")
    public List<Alert> getAlerts() {

        return adminService.getAlerts();
    }

    @GetMapping("/maintenance")
    public List<MaintenanceRecommendation>
    getMaintenance() {

        return adminService.getMaintenance();
    }
}