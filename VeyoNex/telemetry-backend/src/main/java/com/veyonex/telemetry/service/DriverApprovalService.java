package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.RegistrationStatus;
import com.veyonex.telemetry.entity.User;

import com.veyonex.telemetry.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DriverApprovalService {

    private final UserRepository userRepository;

    public DriverApprovalService(
            UserRepository userRepository) {

        this.userRepository =
                userRepository;
    }

    public List<User> getPendingDrivers() {

        return userRepository
                .findByRoleAndRegistrationStatus(
                        "DRIVER",
                        RegistrationStatus.PENDING
                );
    }

    @Transactional
    public User approveDriver(
            Long driverId) {

        User driver =
                userRepository.findById(driverId)
                        .orElseThrow(
                                () ->
                                        new RuntimeException(
                                                "Driver not found"
                                        )
                        );

        if (
                !"DRIVER".equals(
                        driver.getRole()
                )
        ) {
            throw new RuntimeException(
                    "Selected user is not a driver"
            );
        }

        if (
                driver.getRegistrationStatus()
                        == RegistrationStatus.APPROVED
        ) {
            throw new RuntimeException(
                    "Driver is already approved"
            );
        }

        Long nextVehicleId =
                userRepository.findAll()
                        .stream()
                        .map(User::getVehicleId)
                        .filter(
                                vehicleId ->
                                        vehicleId != null
                        )
                        .max(Long::compareTo)
                        .orElse(100L)
                        + 1;

        if (nextVehicleId > 120) {
            throw new RuntimeException(
                    "No simulator vehicles available"
            );
        }

        driver.setVehicleId(
                nextVehicleId
        );

        driver.setRegistrationStatus(
                RegistrationStatus.APPROVED
        );

        return userRepository.save(driver);
    }

    @Transactional
    public User rejectDriver(
            Long driverId) {

        User driver =
                userRepository.findById(driverId)
                        .orElseThrow(
                                () ->
                                        new RuntimeException(
                                                "Driver not found"
                                        )
                        );

        if (
                !"DRIVER".equals(
                        driver.getRole()
                )
        ) {
            throw new RuntimeException(
                    "Selected user is not a driver"
            );
        }

        driver.setVehicleId(null);

        driver.setRegistrationStatus(
                RegistrationStatus.REJECTED
        );

        return userRepository.save(driver);
    }
}