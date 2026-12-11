package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.service.DriverApprovalService;

import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/driver-approvals")
public class DriverApprovalController {

    private final DriverApprovalService driverApprovalService;

    public DriverApprovalController(
            DriverApprovalService driverApprovalService) {

        this.driverApprovalService = driverApprovalService;
    }

    @GetMapping("/pending")
    public List<User> getPendingDrivers() {

        return driverApprovalService
                .getPendingDrivers();
    }

    @PostMapping("/{driverId}/approve")
    public ResponseEntity<Map<String, Object>> approveDriver(
            @PathVariable Long driverId) {

        User approvedDriver = driverApprovalService
                .approveDriver(driverId);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Driver approved successfully",

                        "driverId",
                        approvedDriver.getId(),

                        "vehicleId",
                        approvedDriver.getVehicleId(),

                        "status",
                        approvedDriver
                                .getRegistrationStatus()
                                .name()));
    }

    @PostMapping("/{driverId}/reject")
    public ResponseEntity<Map<String, Object>> rejectDriver(
            @PathVariable Long driverId) {

        User rejectedDriver = driverApprovalService
                .rejectDriver(driverId);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Driver registration rejected",

                        "driverId",
                        rejectedDriver.getId(),

                        "status",
                        rejectedDriver
                                .getRegistrationStatus()
                                .name()));
    }
}