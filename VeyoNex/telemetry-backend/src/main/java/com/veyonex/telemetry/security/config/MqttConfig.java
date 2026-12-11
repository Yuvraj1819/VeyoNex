package com.veyonex.telemetry.security.config;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MqttConfig {

    @Value("${hivemq.username}")
    private String username;

    @Value("${hivemq.password}")
    private String password;

    @Bean
    public MqttConnectOptions mqttConnectOptions() {

        MqttConnectOptions options =
                new MqttConnectOptions();

        options.setUserName(username);

        options.setPassword(
                password.toCharArray());

        options.setAutomaticReconnect(
                true);

        options.setCleanSession(
                false);

        return options;
    }
}