package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;

import com.veyonex.telemetry.repository.TripRepository;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class TripAnalyticsService {

    private final TripRepository tripRepository;

    private final TripRouteService tripRouteService;

    public TripAnalyticsService(
            TripRepository tripRepository,
            TripRouteService tripRouteService) {

        this.tripRepository =
                tripRepository;

        this.tripRouteService =
                tripRouteService;
    }

    public void analyzeTrip(
            Telemetry telemetry) {

        Trip trip = tripRepository
                .findByVehicleIdAndActiveTrue(
                        telemetry.getVehicleId()
                )
                .orElse(null);

        if (trip == null) {
            return;
        }

        if (
                telemetry.getLatitude() == null ||
                telemetry.getLongitude() == null
        ) {
            return;
        }

        /*
         * Save every GPS point for
         * route-history visualization.
         */
        tripRouteService.recordPoint(
                trip,
                telemetry
        );

        /*
         * First telemetry record
         * becomes the trip start location.
         */
        if (trip.getStartLatitude() == null) {

            trip.setStartLatitude(
                    telemetry.getLatitude()
            );

            trip.setStartLongitude(
                    telemetry.getLongitude()
            );

            trip.setPreviousLatitude(
                    telemetry.getLatitude()
            );

            trip.setPreviousLongitude(
                    telemetry.getLongitude()
            );
        }

        /*
         * Calculate the distance from the
         * previous location to the current
         * location.
         */
        if (
                trip.getPreviousLatitude() != null &&
                trip.getPreviousLongitude() != null
        ) {

            double distance =
                    calculateDistance(
                            trip.getPreviousLatitude(),
                            trip.getPreviousLongitude(),
                            telemetry.getLatitude(),
                            telemetry.getLongitude()
                    );

            double existingDistance =
                    trip.getTotalDistance() == null
                            ? 0.0
                            : trip.getTotalDistance();

            trip.setTotalDistance(
                    existingDistance + distance
            );
        }

        /*
         * Save current location for the
         * next distance calculation.
         */
        trip.setPreviousLatitude(
                telemetry.getLatitude()
        );

        trip.setPreviousLongitude(
                telemetry.getLongitude()
        );

        double existingSpeedSum =
                trip.getSpeedSum() == null
                        ? 0.0
                        : trip.getSpeedSum();

        int existingSpeedCount =
                trip.getSpeedCount() == null
                        ? 0
                        : trip.getSpeedCount();

        double currentSpeed =
                telemetry.getSpeed() == null
                        ? 0.0
                        : telemetry.getSpeed();

        trip.setSpeedSum(
                existingSpeedSum + currentSpeed
        );

        trip.setSpeedCount(
                existingSpeedCount + 1
        );

        trip.setAverageSpeed(
                trip.getSpeedSum() /
                        trip.getSpeedCount()
        );

        double existingMaxSpeed =
                trip.getMaxSpeed() == null
                        ? 0.0
                        : trip.getMaxSpeed();

        trip.setMaxSpeed(
                Math.max(
                        existingMaxSpeed,
                        currentSpeed
                )
        );

        long durationSeconds =
                Duration.between(
                        trip.getStartTime(),
                        LocalDateTime.now()
                ).toSeconds();

        trip.setTripDurationSeconds(
                durationSeconds
        );

        /*
         * The latest GPS point is always
         * the current trip end location.
         */
        trip.setEndLatitude(
                telemetry.getLatitude()
        );

        trip.setEndLongitude(
                telemetry.getLongitude()
        );

        tripRepository.save(
                trip
        );
    }

    private double calculateDistance(
            double lat1,
            double lon1,
            double lat2,
            double lon2) {

        final double earthRadius =
                6371.0;

        double latitudeDistance =
                Math.toRadians(
                        lat2 - lat1
                );

        double longitudeDistance =
                Math.toRadians(
                        lon2 - lon1
                );

        double a =
                Math.sin(latitudeDistance / 2) *
                        Math.sin(latitudeDistance / 2) +

                        Math.cos(
                                Math.toRadians(lat1)
                        ) *

                        Math.cos(
                                Math.toRadians(lat2)
                        ) *

                        Math.sin(longitudeDistance / 2) *
                        Math.sin(longitudeDistance / 2);

        double c =
                2 * Math.atan2(
                        Math.sqrt(a),
                        Math.sqrt(1 - a)
                );

        return earthRadius * c;
    }
}