package com.veyonex.telemetry.mqtt;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.service.SseService;
import com.veyonex.telemetry.service.TelemetryService;

import jakarta.annotation.PostConstruct;

import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MqttSubscriber {
        private final SseService sseService;
        private final TelemetryService telemetryService;

        private final ObjectMapper objectMapper = new ObjectMapper();

        @Value("${hivemq.broker-url}")
        private String host;

        @Value("${hivemq.username}")
        private String username;

        @Value("${hivemq.password}")
        private String password;

        private final String topic = "vehicle/telemetry";

        public MqttSubscriber(
                        TelemetryService telemetryService,
                        SseService sseService) {

                this.telemetryService = telemetryService;

                this.sseService = sseService;
        }

        @PostConstruct
        public void start() {

                if (host == null || host.isBlank()) {
                        System.out.println(
                                        "HiveMQ broker URL not configured; skipping MQTT connection.");
                        return;
                }

                try {

                        MqttClient client = new MqttClient(
                                        host,
                                        "telemetry-backend-"
                                                        + System.currentTimeMillis());

                        MqttConnectOptions options = new MqttConnectOptions();

                        options.setUserName(
                                        username);

                        options.setPassword(
                                        password.toCharArray());

                        options.setAutomaticReconnect(
                                        true);

                        options.setCleanSession(
                                        true);

                        client.connect(options);

                        System.out.println(
                                        "Connected to HiveMQ");

                        client.subscribe(
                                        topic,
                                        (receivedTopic,
                                                        message) -> {

                                                String payload = new String(
                                                                message.getPayload());

                                                Telemetry telemetry = objectMapper.readValue(
                                                                payload,
                                                                Telemetry.class);

                                                Telemetry saved = telemetryService.save(
                                                                telemetry);

                                                sseService.send(saved);

                                                System.out.println(
                                                                "Telemetry saved: "
                                                                                + telemetry.getVehicleId());
                                        });

                        System.out.println(
                                        "Subscribed to topic: "
                                                        + topic);

                } catch (Exception ex) {

                        ex.printStackTrace();
                }
        }
}