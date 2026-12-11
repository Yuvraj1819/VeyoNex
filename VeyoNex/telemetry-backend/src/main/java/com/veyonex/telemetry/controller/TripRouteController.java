package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.TripRoutePoint;
import com.veyonex.telemetry.service.TripRouteService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trip-routes")
public class TripRouteController {

    private final TripRouteService tripRouteService;

    public TripRouteController(
            TripRouteService tripRouteService) {

        this.tripRouteService =
                tripRouteService;
    }

    @GetMapping(
            "/trip/{tripId}"
    )
    public List<TripRoutePoint>
    getTripRoute(
            @PathVariable Long tripId) {

        return tripRouteService
                .getTripRoute(
                        tripId
                );
    }

    @GetMapping(
            "/vehicle/{vehicleId}"
    )
    public List<TripRoutePoint>
    getVehicleRoute(
            @PathVariable Long vehicleId) {

        return tripRouteService
                .getVehicleRoute(
                        vehicleId
                );
    }
}