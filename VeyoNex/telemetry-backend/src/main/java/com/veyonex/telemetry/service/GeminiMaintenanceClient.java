package com.veyonex.telemetry.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.veyonex.telemetry.dto.MaintenancePrediction;
import com.veyonex.telemetry.dto.VehicleTelemetrySummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
public class GeminiMaintenanceClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiMaintenanceClient.class);

    private static final Set<String> VALID_URGENCIES = Set.of(
            "LOW",
            "MEDIUM",
            "HIGH",
            "CRITICAL"
    );

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiUrl;
    private final String apiKey;

    public GeminiMaintenanceClient(
            @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-3.8-flash:generateContent}")
            String apiUrl,
            @Value("${gemini.api.key:}")
            String apiKey,
            @Value("${gemini.api.timeout-ms:15000}")
            int timeoutMs) {

        this.apiUrl = apiUrl;
        this.apiKey = apiKey == null ? "" : apiKey.trim();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(timeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(timeoutMs));

        this.restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .build();
    }

    public boolean isConfigured() {
        return !apiKey.isBlank();
    }

    public MaintenancePrediction predict(VehicleTelemetrySummary summary) {
        if (!isConfigured()) {
            throw new GeminiApiException("GEMINI_API_KEY is not configured");
        }

        Map<String, Object> requestBody = buildRequestBody(summary);

        try {
            String rawResponse = restClient.post()
                    .uri(apiUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-goog-api-key", apiKey)
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);

            if (rawResponse == null || rawResponse.isBlank()) {
                throw new GeminiApiException("Gemini API returned an empty response body");
            }

            return parseResponse(rawResponse);
        } catch (RestClientResponseException ex) {
            int status = ex.getStatusCode().value();
            if (status == 429) {
                log.warn("Gemini API rate limit reached (HTTP 429) for {}", summary.vehicleRef());
                throw new GeminiApiException("Gemini API rate limited (HTTP 429)", ex);
            }
            log.warn("Gemini API returned HTTP {} for {}", status, summary.vehicleRef());
            throw new GeminiApiException("Gemini API HTTP error " + status, ex);
        } catch (RestClientException ex) {
            log.warn("Gemini API request failed or timed out for {}: {}",
                    summary.vehicleRef(), ex.getMessage());
            throw new GeminiApiException("Gemini API request failed", ex);
        }
    }

    Map<String, Object> buildRequestBody(VehicleTelemetrySummary summary) {
        String prompt = buildPrompt(summary);

        Map<String, Object> properties = new LinkedHashMap<>();
        properties.put("urgency", Map.of(
                "type", "STRING",
                "enum", List.of("LOW", "MEDIUM", "HIGH", "CRITICAL")
        ));
        properties.put("component", Map.of("type", "STRING"));
        properties.put("predictedIssue", Map.of("type", "STRING"));
        properties.put("recommendedAction", Map.of("type", "STRING"));
        properties.put("estimatedTimeframe", Map.of("type", "STRING"));
        properties.put("confidence", Map.of(
                "type", "NUMBER",
                "description", "Prediction confidence score between 0.0 and 1.0"
        ));

        Map<String, Object> schema = Map.of(
                "type", "OBJECT",
                "properties", properties,
                "required", List.of(
                        "urgency",
                        "component",
                        "predictedIssue",
                        "recommendedAction",
                        "estimatedTimeframe",
                        "confidence"
                )
        );

        Map<String, Object> generationConfig = Map.of(
                "temperature", 0.2,
                "responseMimeType", "application/json",
                "responseSchema", schema
        );

        return Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                ),
                "generationConfig", generationConfig
        );
    }

    String buildPrompt(VehicleTelemetrySummary summary) {
        String summaryJson;
        try {
            summaryJson = objectMapper.writerWithDefaultPrettyPrinter()
                    .writeValueAsString(summary);
        } catch (Exception ex) {
            summaryJson = summary.toString();
        }

        return """
                You are an automotive predictive maintenance analyst.
                Analyze the following anonymized, aggregated vehicle telemetry summary and identify the single most important preventive or predictive maintenance recommendation.
                Respond with strict JSON only (no markdown fences, no extra prose) matching exactly this schema:
                {
                  "urgency": "LOW | MEDIUM | HIGH | CRITICAL",
                  "component": "Short vehicle subsystem or component name",
                  "predictedIssue": "Concise diagnosis grounded in the telemetry trends",
                  "recommendedAction": "Specific inspection or maintenance action (advisory only)",
                  "estimatedTimeframe": "e.g., Immediate, Within 24-48 hours, Within 2 weeks, At next scheduled service",
                  "confidence": 0.0
                }

                Guidelines:
                - confidence must be a number between 0.0 and 1.0 reflecting data sufficiency and trend strength.
                - Mark CRITICAL only for active severe risks (e.g., repeated engine temp > 110C, severe oil pressure loss < 20 psi, critical battery drop).
                - Mark HIGH for strong early-warning trends (e.g., frequent high RPM > 5000, elevated temperatures, declining battery voltage trend, prolonged high-load driving).
                - Mark MEDIUM for upcoming wear/service needs (e.g., odometer past 20000 km, elevated idling wear, low safety score / harsh braking).
                - Mark LOW when telemetry looks healthy and only routine preventive care is needed.
                - Keep each string concise and advisory.

                Anonymized telemetry summary:
                """ + summaryJson;
    }

    MaintenancePrediction parseResponse(String rawResponse) {
        try {
            JsonNode root = objectMapper.readTree(rawResponse);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                throw new GeminiApiException("Gemini response missing candidates");
            }

            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                throw new GeminiApiException("Gemini response missing content parts");
            }

            StringBuilder textBuilder = new StringBuilder();
            for (JsonNode part : parts) {
                if (part.hasNonNull("text")) {
                    textBuilder.append(part.get("text").asText());
                }
            }

            String jsonText = extractJsonObject(textBuilder.toString());
            JsonNode predictionNode = objectMapper.readTree(jsonText);

            String urgency = normalizeUrgency(predictionNode.path("urgency").asText(""));
            String component = requireText(predictionNode, "component");
            String predictedIssue = requireText(predictionNode, "predictedIssue");
            String recommendedAction = requireText(predictionNode, "recommendedAction");
            String estimatedTimeframe = predictionNode.path("estimatedTimeframe").asText("").trim();
            if (estimatedTimeframe.isEmpty()) {
                estimatedTimeframe = defaultTimeframeFor(urgency);
            }
            Double confidence = parseConfidence(predictionNode.path("confidence"));

            return new MaintenancePrediction(
                    urgency,
                    component,
                    predictedIssue,
                    recommendedAction,
                    estimatedTimeframe,
                    confidence
            );
        } catch (GeminiApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GeminiApiException("Failed to parse Gemini JSON response", ex);
        }
    }

    private Double parseConfidence(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return 0.75;
        }

        double raw;
        if (node.isNumber()) {
            raw = node.asDouble();
        } else if (node.isTextual()) {
            String text = node.asText().trim().replace("%", "");
            if (text.isEmpty()) {
                return 0.75;
            }
            try {
                raw = Double.parseDouble(text);
            } catch (NumberFormatException ex) {
                throw new GeminiApiException("Invalid confidence value from Gemini: " + text, ex);
            }
        } else {
            throw new GeminiApiException("Invalid confidence type from Gemini");
        }

        if (raw > 1.0 && raw <= 100.0) {
            raw = raw / 100.0;
        }
        double clamped = Math.max(0.0, Math.min(1.0, raw));
        return Math.round(clamped * 100.0) / 100.0;
    }

    private String extractJsonObject(String rawText) {
        String cleaned = rawText == null ? "" : rawText.trim();
        if (cleaned.startsWith("```")) {
            int firstNewline = cleaned.indexOf('\n');
            if (firstNewline >= 0) {
                cleaned = cleaned.substring(firstNewline + 1);
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
            cleaned = cleaned.trim();
        }

        int start = cleaned.indexOf('{');
        int end = cleaned.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return cleaned.substring(start, end + 1);
        }

        throw new GeminiApiException("Gemini output did not contain a JSON object");
    }

    private String normalizeUrgency(String value) {
        String normalized = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!VALID_URGENCIES.contains(normalized)) {
            throw new GeminiApiException("Invalid urgency value from Gemini: " + normalized);
        }
        return normalized;
    }

    private String requireText(JsonNode node, String fieldName) {
        String value = node.path(fieldName).asText("").trim();
        if (value.isEmpty()) {
            throw new GeminiApiException("Missing required field from Gemini: " + fieldName);
        }
        return value;
    }

    private String defaultTimeframeFor(String urgency) {
        return switch (urgency) {
            case "CRITICAL" -> "Immediate";
            case "HIGH" -> "Within 24-48 hours";
            case "MEDIUM" -> "Within 1-2 weeks";
            default -> "At next scheduled service";
        };
    }

    public static class GeminiApiException extends RuntimeException {
        public GeminiApiException(String message) {
            super(message);
        }

        public GeminiApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
