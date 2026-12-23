package com.veyonex.telemetry.service;

import com.veyonex.telemetry.dto.MaintenancePrediction;
import com.veyonex.telemetry.dto.VehicleTelemetrySummary;
import com.veyonex.telemetry.entity.MaintenanceRecommendation;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.repository.AlertRepository;
import com.veyonex.telemetry.repository.DriverBehaviorRepository;
import com.veyonex.telemetry.repository.MaintenanceRecommendationRepository;
import com.veyonex.telemetry.repository.TelemetryRepository;
import com.veyonex.telemetry.repository.TripRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MaintenanceServiceTest {

    @Mock
    private MaintenanceRecommendationRepository maintenanceRepository;
    @Mock
    private TelemetryRepository telemetryRepository;
    @Mock
    private TripRepository tripRepository;
    @Mock
    private DriverBehaviorRepository driverBehaviorRepository;
    @Mock
    private AlertRepository alertRepository;
    @Mock
    private GeminiMaintenanceClient geminiClient;
    @Mock
    private SseService sseService;

    private MaintenanceService newService() {
        return new MaintenanceService(
                maintenanceRepository,
                telemetryRepository,
                tripRepository,
                driverBehaviorRepository,
                alertRepository,
                geminiClient,
                sseService,
                72,
                60
        );
    }

    @Test
    void parseResponseHandlesConfidenceAndFencedJson() {
        GeminiMaintenanceClient client = new GeminiMaintenanceClient(
                "https://example.invalid",
                "",
                5000
        );

        String fenced = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "```json\\n{\\"urgency\\":\\"HIGH\\",\\"component\\":\\"Cooling System\\",\\"predictedIssue\\":\\"Elevated coolant temperature trend\\",\\"recommendedAction\\":\\"Inspect radiator and coolant level\\",\\"estimatedTimeframe\\":\\"Within 48 hours\\",\\"confidence\\":0.87}\\n```"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        MaintenancePrediction prediction = client.parseResponse(fenced);
        assertEquals("HIGH", prediction.urgency());
        assertEquals("Cooling System", prediction.component());
        assertEquals("Within 48 hours", prediction.estimatedTimeframe());
        assertEquals(0.87, prediction.confidence());
    }

    @Test
    void parseResponseNormalizesPercentageConfidenceAndRejectsBadUrgency() {
        GeminiMaintenanceClient client = new GeminiMaintenanceClient(
                "https://example.invalid",
                "",
                5000
        );

        String pctResponse = """
                {
                  "candidates": [
                    {
                      "content": {
                        "parts": [
                          {
                            "text": "{\\"urgency\\":\\"MEDIUM\\",\\"component\\":\\"Brakes\\",\\"predictedIssue\\":\\"Pad wear\\",\\"recommendedAction\\":\\"Inspect pads\\",\\"estimatedTimeframe\\":\\"Within 2 weeks\\",\\"confidence\\":\\"82%\\"}"
                          }
                        ]
                      }
                    }
                  ]
                }
                """;

        assertEquals(0.82, client.parseResponse(pctResponse).confidence());

        String invalidUrgency = pctResponse.replace("MEDIUM", "EXTREME");
        assertThrows(
                GeminiMaintenanceClient.GeminiApiException.class,
                () -> client.parseResponse(invalidUrgency)
        );
    }

    @Test
    void tier1InstantRulesTriggerSynchronouslyWithoutGemini() {
        MaintenanceService service = newService();

        Telemetry first = new Telemetry();
        first.setVehicleId(104L);
        first.setEngineTemp(115.0);
        first.setOilPressure(15.0);
        first.setBatteryVoltage(12.8);
        first.setRpm(3200);
        first.setFuelLevel(50.0);
        first.setOdometer(10000.0);

        when(maintenanceRepository.findTopByVehicleIdAndComponentAndSourceOrderByCreatedAtDesc(
                anyLong(), anyString(), eq("RULE_BASED")))
                .thenReturn(Optional.empty());
        when(maintenanceRepository.save(any(MaintenanceRecommendation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.evaluateInstantRules(first);

        // Second reading with sudden battery voltage drop (12.8V -> 11.0V)
        Telemetry second = new Telemetry();
        second.setVehicleId(104L);
        second.setEngineTemp(90.0);
        second.setOilPressure(40.0);
        second.setBatteryVoltage(11.0);
        second.setRpm(2500);
        second.setFuelLevel(50.0);
        second.setOdometer(10001.0);

        service.evaluateInstantRules(second);

        verifyNoInteractions(geminiClient);

        ArgumentCaptor<MaintenanceRecommendation> captor =
                ArgumentCaptor.forClass(MaintenanceRecommendation.class);
        verify(maintenanceRepository, times(3)).save(captor.capture());

        List<MaintenanceRecommendation> saved = captor.getAllValues();
        assertTrue(saved.stream().allMatch(rec -> "RULE_BASED".equals(rec.getSource())));
        assertTrue(saved.stream().anyMatch(rec -> "Cooling System".equals(rec.getComponent())
                && "CRITICAL".equals(rec.getUrgency())));
        assertTrue(saved.stream().anyMatch(rec -> "Lubrication & Oil System".equals(rec.getComponent())
                && "CRITICAL".equals(rec.getUrgency())));
        assertTrue(saved.stream().anyMatch(rec -> "Battery & Charging System".equals(rec.getComponent())
                && "Sudden battery voltage drop detected (12.8V → 11.0V).".equals(rec.getPredictedIssue())));
        verify(sseService, times(3)).sendEvent(eq("maintenance"), any(MaintenanceRecommendation.class));
    }

    @Test
    void tier1InstantRulesRespectCooldownDeduplication() {
        MaintenanceService service = newService();

        MaintenanceRecommendation recent = new MaintenanceRecommendation();
        recent.setVehicleId(104L);
        recent.setComponent("Cooling System");
        recent.setSource("RULE_BASED");
        recent.setCreatedAt(LocalDateTime.now().minusSeconds(10));

        when(maintenanceRepository.findTopByVehicleIdAndComponentAndSourceOrderByCreatedAtDesc(
                104L, "Cooling System", "RULE_BASED"))
                .thenReturn(Optional.of(recent));

        Telemetry sample = new Telemetry();
        sample.setVehicleId(104L);
        sample.setEngineTemp(118.0);

        service.evaluateInstantRules(sample);

        verify(maintenanceRepository, never()).save(any());
        verify(sseService, never()).sendEvent(anyString(), any());
    }

    @Test
    void buildSummaryStripsPiiAndGpsAndIncludesNewAggregates() {
        MaintenanceService service = newService();

        Telemetry s1 = new Telemetry();
        s1.setId(1L);
        s1.setVehicleId(104L);
        s1.setSpeed(0.0);
        s1.setEngineTemp(92.0);
        s1.setBatteryVoltage(12.6);
        s1.setOilPressure(42.0);
        s1.setFuelLevel(60.0);
        s1.setRpm(850);
        s1.setOdometer(12000.0);
        s1.setLatitude(18.5204);
        s1.setLongitude(73.8567);
        s1.setRecordedAt(LocalDateTime.now().minusMinutes(10));

        Telemetry s2 = new Telemetry();
        s2.setId(2L);
        s2.setVehicleId(104L);
        s2.setSpeed(50.0);
        s2.setEngineTemp(98.0);
        s2.setBatteryVoltage(11.9);
        s2.setOilPressure(35.0);
        s2.setFuelLevel(58.0);
        s2.setRpm(3200);
        s2.setOdometer(12005.0);
        s2.setLatitude(18.5300);
        s2.setLongitude(73.8600);
        s2.setRecordedAt(LocalDateTime.now());

        when(telemetryRepository.findByVehicleIdAndRecordedAtAfterOrderByRecordedAtDesc(eq(104L), any()))
                .thenReturn(List.of(s2, s1));
        when(tripRepository.findTop10ByVehicleIdOrderByStartTimeDesc(104L))
                .thenReturn(List.of());
        when(driverBehaviorRepository.findByVehicleId(104L))
                .thenReturn(Optional.empty());
        when(alertRepository.findTop20ByVehicleIdOrderByCreatedAtDesc(104L))
                .thenReturn(List.of());

        VehicleTelemetrySummary summary = service.buildSummary(104L).orElseThrow();
        assertEquals("VEH-104", summary.vehicleRef());
        assertEquals(-0.7, summary.batteryVoltageTrendDelta());
        assertEquals(35.0, summary.minOilPressure());
        assertEquals(1L, summary.idleSamples());

        GeminiMaintenanceClient client = new GeminiMaintenanceClient("https://example.invalid", "", 5000);
        String prompt = client.buildPrompt(summary);
        assertTrue(prompt.contains("VEH-104"));
        assertFalse(prompt.contains("18.5204"));
        assertFalse(prompt.contains("73.8567"));
        assertFalse(prompt.contains("\"vehicleId\""));
    }

    @Test
    void analyzeVehiclePersistsAiPredictiveAndFallsBackToRuleBased() {
        MaintenanceService service = newService();

        Telemetry sample = new Telemetry();
        sample.setId(10L);
        sample.setVehicleId(104L);
        sample.setSpeed(80.0);
        sample.setEngineTemp(116.5);
        sample.setFuelLevel(40.0);
        sample.setRpm(4200);
        sample.setOdometer(15000.0);
        sample.setRecordedAt(LocalDateTime.now());

        when(telemetryRepository.findByVehicleIdAndRecordedAtAfterOrderByRecordedAtDesc(eq(104L), any()))
                .thenReturn(List.of(sample));
        when(tripRepository.findTop10ByVehicleIdOrderByStartTimeDesc(104L))
                .thenReturn(List.of());
        when(driverBehaviorRepository.findByVehicleId(104L))
                .thenReturn(Optional.empty());
        when(alertRepository.findTop20ByVehicleIdOrderByCreatedAtDesc(104L))
                .thenReturn(List.of());
        when(maintenanceRepository.save(any(MaintenanceRecommendation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // 1. Happy path -> AI_PREDICTIVE
        when(geminiClient.predict(any()))
                .thenReturn(new MaintenancePrediction(
                        "HIGH",
                        "Cooling System",
                        "Recurring thermal load spikes",
                        "Inspect coolant circulation",
                        "Within 48 hours",
                        0.88
                ));

        MaintenanceRecommendation aiResult = service.analyzeVehicle(104L).orElseThrow();
        assertEquals("AI_PREDICTIVE", aiResult.getSource());
        assertEquals(0.88, aiResult.getConfidence());
        verify(sseService).sendEvent(eq("maintenance"), eq(aiResult));

        // 2. Fallback on 429 -> RULE_BASED
        when(geminiClient.predict(any()))
                .thenThrow(new GeminiMaintenanceClient.GeminiApiException("Gemini API rate limited (HTTP 429)"));

        MaintenanceRecommendation fallbackResult = service.analyzeVehicle(104L).orElseThrow();
        assertEquals("RULE_BASED", fallbackResult.getSource());
        assertEquals("CRITICAL", fallbackResult.getUrgency());
        assertEquals("Cooling System", fallbackResult.getComponent());
        verify(sseService).sendEvent(eq("maintenance"), eq(fallbackResult));
    }
}
