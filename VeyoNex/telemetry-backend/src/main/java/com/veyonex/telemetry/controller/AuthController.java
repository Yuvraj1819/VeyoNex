package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.dto.LoginRequest;
import com.veyonex.telemetry.dto.LoginResponse;
import com.veyonex.telemetry.dto.RegisterRequest;
import com.veyonex.telemetry.service.AuthService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(
            AuthService authService) {

        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<String> register(
            @RequestBody RegisterRequest request) {

        String message =
                authService.registerDriver(
                        request);

        return ResponseEntity.ok(
                message);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @RequestBody LoginRequest request) {

        LoginResponse response =
                authService.login(
                        request);

        return ResponseEntity.ok(
                response);
    }
}