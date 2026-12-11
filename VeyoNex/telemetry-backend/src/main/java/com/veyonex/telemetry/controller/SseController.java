package com.veyonex.telemetry.controller;

import com.veyonex.telemetry.service.SseService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
public class SseController {

    private final SseService sseService;

    public SseController(
            SseService sseService) {

        this.sseService = sseService;
    }

    @GetMapping("/api/telemetry/stream")
    public SseEmitter stream() {

        return sseService.subscribe();
    }
}