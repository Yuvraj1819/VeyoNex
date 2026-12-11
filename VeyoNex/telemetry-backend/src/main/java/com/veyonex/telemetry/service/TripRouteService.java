package com.veyonex.telemetry.service;

import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.entity.TripRoutePoint;

import com.veyonex.telemetry.repository.TripRoutePointRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TripRouteService {

    private final TripRoutePointRepository
            tripRoutePointRepository;

    public TripRouteService(
            TripRoutePointRepository
                    tripRoutePointRepository) {

        this.tripRoutePointRepository =
                tripRoutePointRepository;
    }

    public TripRoutePoint recordPoint(
            Trip trip,
            Telemetry telemetry) {

        if (
                trip == null ||
                telemetry == null ||
                telemetry.getLatitude() == null ||
                telemetry.getLongitude() == null
        ) {
            return null;
        }

        TripRoutePoint point =
                new TripRoutePoint();

        point.setTripId(
                trip.getId()
        );

        point.setVehicleId(
                telemetry.getVehicleId()
        );

        point.setLatitude(
                telemetry.getLatitude()
        );

        point.setLongitude(
                telemetry.getLongitude()
        );

        point.setSpeed(
                telemetry.getSpeed()
        );

        point.setRecordedAt(
                LocalDateTime.now()
        );

        return tripRoutePointRepository.save(
                point
        );
    }

    public List<TripRoutePoint>
    getTripRoute(Long tripId) {

        return tripRoutePointRepository
                .findByTripIdOrderByRecordedAtAsc(
                        tripId
                );
    }

    public List<TripRoutePoint>
    getVehicleRoute(Long vehicleId) {

        return tripRoutePointRepository
                .findByVehicleIdOrderByRecordedAtAsc(
                        vehicleId
                );
    }
}