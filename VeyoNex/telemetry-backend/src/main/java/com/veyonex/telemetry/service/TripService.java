package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.repository.TripRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.time.Duration;

@Service
public class TripService {

    private final TripRepository tripRepository;

    public TripService(
            TripRepository tripRepository) {

        this.tripRepository = tripRepository;
    }

    public Trip startTrip(Long vehicleId) {

        Trip trip = new Trip();

        trip.setVehicleId(vehicleId);

        trip.setActive(true);

        trip.setStartTime(LocalDateTime.now());

        trip.setTotalDistance(0.0);

        trip.setAverageSpeed(0.0);

        trip.setMaxSpeed(0.0);

        trip.setSpeedSum(0.0);

        trip.setSpeedCount(0);

        trip.setPreviousLatitude(null);

        trip.setPreviousLongitude(null);

        return tripRepository.save(trip);
    }

    public Trip stopTrip(Long vehicleId) {

        Trip trip = tripRepository
                .findByVehicleIdAndActiveTrue(vehicleId)
                .orElseThrow();

        trip.setActive(false);

        trip.setEndTime(LocalDateTime.now());

        trip.setTripDurationSeconds(
                Duration.between(
                        trip.getStartTime(),
                        trip.getEndTime())
                        .toSeconds());

        return tripRepository.save(trip);
    }
}
