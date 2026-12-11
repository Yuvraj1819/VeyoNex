package com.veyonex.simulator;

public class VehicleState {

    public Long vehicleId;

    public double currentSpeed;

    public double fuelLevel;

    public double latitude;

    public double longitude;

    public double odometer;

    public VehicleSimulator.DrivingMode mode;

    public long lastModeChange;

    public VehicleState(
            Long vehicleId,
            double latitude,
            double longitude) {

        this.vehicleId = vehicleId;

        this.latitude = latitude;
        this.longitude = longitude;

        this.fuelLevel = 100.0;

        this.currentSpeed = 0;

        this.odometer = 15000.0;

        this.mode =
                VehicleSimulator.DrivingMode.CITY;

        this.lastModeChange =
                System.currentTimeMillis();
    }
}