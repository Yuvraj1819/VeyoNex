package com.veyonex.telemetry.dto;

public class AdminDriverResponse {

    private Long id;
    private String username;
    private String fullName;
    private String email;
    private String licenseNumber;
    private Long vehicleId;

    public AdminDriverResponse() {
    }

    public AdminDriverResponse(
            Long id,
            String username,
            String fullName,
            String email,
            String licenseNumber,
            Long vehicleId) {

        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.email = email;
        this.licenseNumber = licenseNumber;
        this.vehicleId = vehicleId;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getLicenseNumber() {
        return licenseNumber;
    }

    public Long getVehicleId() {
        return vehicleId;
    }
}