package com.veyonex.telemetry.service;

import com.veyonex.telemetry.dto.AdminDriverResponse;
import com.veyonex.telemetry.entity.Alert;
import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.repository.AlertRepository;
import com.veyonex.telemetry.repository.MaintenanceRecommendationRepository;
import com.veyonex.telemetry.repository.TelemetryRepository;
import com.veyonex.telemetry.repository.TripRepository;
import com.veyonex.telemetry.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final TelemetryRepository telemetryRepository;
    private final AlertRepository alertRepository;
    private final TripRepository tripRepository;
    private final MaintenanceRecommendationRepository
            maintenanceRepository;

    public AdminService(
            UserRepository userRepository,
            TelemetryRepository telemetryRepository,
            AlertRepository alertRepository,
            TripRepository tripRepository,
            MaintenanceRecommendationRepository
                    maintenanceRepository) {

        this.userRepository = userRepository;
        this.telemetryRepository = telemetryRepository;
        this.alertRepository = alertRepository;
        this.tripRepository = tripRepository;
        this.maintenanceRepository = maintenanceRepository;
    }

    public List<AdminDriverResponse> getDrivers() {

        return userRepository
                .findByRole("DRIVER")
                .stream()
                .map(this::toDriverResponse)
                .toList();
    }

    public List<Telemetry> getLatestVehicleTelemetry() {

        return userRepository
                .findByRole("DRIVER")
                .stream()
                .map(User::getVehicleId)
                .filter(Objects::nonNull)
                .distinct()
                .map(
                        telemetryRepository::
                        findTopByVehicleIdOrderByIdDesc
                )
                .filter(Objects::nonNull)
                .toList();
    }

    public List<Alert> getAlerts() {
        return alertRepository.findAll();
    }

    public List<Trip> getTrips() {
        return tripRepository.findAll();
    }

    public List<MaintenanceRecommendation>
    getMaintenance() {

        return maintenanceRepository.findAllByOrderByCreatedAtDesc();
    }

    private AdminDriverResponse toDriverResponse(
            User user) {

        return new AdminDriverResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.getLicenseNumber(),
                user.getVehicleId()
        );
    }
}