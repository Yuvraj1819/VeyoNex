package com.veyonex.telemetry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class LoginResponse {

    private String token;

    private Long id;

    private String username;

    private String fullName;

    private Long vehicleId;

    private String role;
}