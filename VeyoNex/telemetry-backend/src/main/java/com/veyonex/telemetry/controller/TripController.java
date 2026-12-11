package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.repository.TripRepository;
import com.veyonex.telemetry.service.TripService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;
    private final TripRepository tripRepository;

    public TripController(
            TripService tripService,
            TripRepository tripRepository) {

        this.tripService = tripService;
        this.tripRepository = tripRepository;
    }

    @PostMapping("/start/{vehicleId}")
    public Trip startTrip(
            @PathVariable Long vehicleId) {

        return tripService.startTrip(vehicleId);
    }

    @PostMapping("/stop/{vehicleId}")
    public Trip stopTrip(
            @PathVariable Long vehicleId) {

        return tripService.stopTrip(vehicleId);
    }

    @GetMapping("/active/{vehicleId}")
    public boolean isTripActive(
            @PathVariable Long vehicleId) {

        return tripRepository
                .findByVehicleIdAndActiveTrue(
                        vehicleId)
                .isPresent();
    }

    @GetMapping
    public List<Trip> getTrips() {

        return tripRepository.findAll();
    }
}