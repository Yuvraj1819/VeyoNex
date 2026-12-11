package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.DriverBehavior;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.repository.DriverBehaviorRepository;
import org.springframework.stereotype.Service;

@Service
public class DriverBehaviorService {

    private final DriverBehaviorRepository repository;

    private Double previousSpeed = null;

    public DriverBehaviorService(
            DriverBehaviorRepository repository) {

        this.repository = repository;
    }

    public void analyze(Telemetry telemetry) {

        DriverBehavior behavior =
                repository.findByVehicleId(
                                telemetry.getVehicleId())
                        .orElseGet(() -> {

                            DriverBehavior newBehavior =
                                    new DriverBehavior();

                            newBehavior.setVehicleId(
                                    telemetry.getVehicleId());

                            newBehavior.setOverspeedCount(0);
                            newBehavior.setHarshBrakingCount(0);
                            newBehavior.setRapidAccelerationCount(0);
                            newBehavior.setSafetyScore(100);

                            return newBehavior;
                        });

        // Overspeed
        if (telemetry.getSpeed() > 100) {

            behavior.setOverspeedCount(
                    behavior.getOverspeedCount() + 1);
        }

        // Check speed difference
        if (previousSpeed != null) {

            double difference =
                    telemetry.getSpeed()
                            - previousSpeed;

            // Rapid acceleration
            if (difference > 20) {

                behavior.setRapidAccelerationCount(
                        behavior.getRapidAccelerationCount() + 1);
            }

            // Harsh braking
            if (difference < -20) {

                behavior.setHarshBrakingCount(
                        behavior.getHarshBrakingCount() + 1);
            }
        }

        previousSpeed = telemetry.getSpeed();

        // Calculate score
        int score =
                100
                        - (behavior.getOverspeedCount() * 5)
                        - (behavior.getHarshBrakingCount() * 3)
                        - (behavior.getRapidAccelerationCount() * 2);

        if (score < 0) {
            score = 0;
        }

        behavior.setSafetyScore(score);

        repository.save(behavior);
    }
}