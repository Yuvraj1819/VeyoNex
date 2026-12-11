package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.entity.Alert;
import com.veyonex.telemetry.repository.AlertRepository;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final AlertRepository repository;

    public AlertController(
            AlertRepository repository) {

        this.repository = repository;
    }

    @GetMapping
    public List<Alert> getAlerts() {

        return repository.findAll();
    }
}