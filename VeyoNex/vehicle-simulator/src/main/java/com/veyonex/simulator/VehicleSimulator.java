package com.veyonex.simulator;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class VehicleSimulator {

    enum DrivingMode {
        PARKED,
        CITY,
        HIGHWAY,
        TRAFFIC
    }

    public static void main(String[] args)
            throws Exception {

        Random random = new Random();

        ObjectMapper mapper =
                new ObjectMapper();

        String broker =
                "ssl://9a1cb55e311e459691505c75443cfbe6.s1.eu.hivemq.cloud:8883";

        String username =
                "hivemq.webclient.1789379941573";

        String password =
                "VXvtO6lDD7D@anGd7oDOk$IVzC5SE1Ao";

        MqttClient mqttClient =
                new MqttClient(
                        broker,
                        "vehicle-simulator-"
                                + System.currentTimeMillis());

        MqttConnectOptions options =
                new MqttConnectOptions();

        options.setUserName(
                username);

        options.setPassword(
                password.toCharArray());

        options.setAutomaticReconnect(
                true);

        options.setCleanSession(
                true);

        mqttClient.setCallback(
                new MqttCallback() {

                    @Override
                    public void connectionLost(
                            Throwable cause) {

                        System.out.println(
                                "MQTT Connection Lost: "
                                        + cause.getMessage());
                    }

                    @Override
                    public void messageArrived(
                            String topic,
                            MqttMessage message) {
                    }

                    @Override
                    public void deliveryComplete(
                            IMqttDeliveryToken token) {
                    }
                });

        mqttClient.connect(options);

        System.out.println(
                "Connected to HiveMQ");

        List<VehicleState> vehicles =
                new ArrayList<>();

        for (long vehicleId = 101;
             vehicleId <= 110;
             vehicleId++) {

            vehicles.add(

                    new VehicleState(

                            vehicleId,

                            18.5204
                                    + ((vehicleId - 101) * 0.001),

                            73.8567
                                    + ((vehicleId - 101) * 0.001)
                    )
            );
        }

        while (true) {

            for (VehicleState vehicle :
                    vehicles) {

                simulateVehicle(
                        vehicle,
                        random,
                        mapper,
                        mqttClient);
            }

            Thread.sleep(2000);
        }
    }

    private static void simulateVehicle(

            VehicleState vehicle,

            Random random,

            ObjectMapper mapper,

            MqttClient mqttClient)

            throws Exception {

        if (System.currentTimeMillis()
                - vehicle.lastModeChange
                > 60000) {

            vehicle.mode =
                    DrivingMode.values()[
                            random.nextInt(4)
                    ];

            vehicle.lastModeChange =
                    System.currentTimeMillis();
        }

        switch (vehicle.mode) {

            case PARKED ->
                    vehicle.currentSpeed =
                            Math.max(
                                    0,
                                    vehicle.currentSpeed - 5);

            case CITY -> {

                vehicle.currentSpeed +=
                        random.nextInt(11) - 5;

                vehicle.currentSpeed =
                        Math.max(
                                20,
                                Math.min(
                                        60,
                                        vehicle.currentSpeed));
            }

            case HIGHWAY -> {

                vehicle.currentSpeed +=
                        random.nextInt(11) - 5;

                vehicle.currentSpeed =
                        Math.max(
                                80,
                                Math.min(
                                        120,
                                        vehicle.currentSpeed));
            }

            case TRAFFIC -> {

                vehicle.currentSpeed +=
                        random.nextInt(11) - 5;

                vehicle.currentSpeed =
                        Math.max(
                                0,
                                Math.min(
                                        30,
                                        vehicle.currentSpeed));
            }
        }

        double engineTemp =
                75 + (vehicle.currentSpeed * 0.30);

        vehicle.fuelLevel -=
                vehicle.currentSpeed * 0.0005;

        if (vehicle.fuelLevel < 0) {

            vehicle.fuelLevel = 0;
        }

        if (vehicle.currentSpeed > 5) {

            vehicle.latitude +=
                    0.0001 +
                            random.nextDouble()
                                    * 0.00005;

            vehicle.longitude +=
                    0.0001 +
                            random.nextDouble()
                                    * 0.00005;
        }

        vehicle.odometer +=
                vehicle.currentSpeed / 3600.0;

        Telemetry telemetry =
                new Telemetry();

        telemetry.vehicleId =
                vehicle.vehicleId;

        telemetry.speed =
                Math.round(
                        vehicle.currentSpeed * 10)
                        / 10.0;

        telemetry.engineTemp =
                Math.round(
                        engineTemp * 10)
                        / 10.0;

        telemetry.fuelLevel =
                Math.round(
                        vehicle.fuelLevel * 10)
                        / 10.0;

        telemetry.latitude =
                vehicle.latitude;

        telemetry.longitude =
                vehicle.longitude;

        telemetry.odometer =
                Math.round(
                        vehicle.odometer * 10)
                        / 10.0;

        telemetry.rpm =
                1000 +
                        (int)
                                (vehicle.currentSpeed * 40);

        String json =
                mapper.writeValueAsString(
                        telemetry);

        MqttMessage message =
                new MqttMessage(
                        json.getBytes());

        message.setQos(1);

        try {

            if (mqttClient.isConnected()) {

                mqttClient.publish(
                        "vehicle/telemetry",
                        message);

                System.out.println(
                        "Vehicle "
                                + vehicle.vehicleId
                                + " | Speed="
                                + telemetry.speed
                                + " | Fuel="
                                + telemetry.fuelLevel
                                + " | Published To MQTT");

            } else {

                System.out.println(
                        "MQTT not connected. Skipping vehicle "
                                + vehicle.vehicleId);
            }

        } catch (Exception ex) {

            System.out.println(
                    "Publish failed for vehicle "
                            + vehicle.vehicleId);

            ex.printStackTrace();
        }
    }
}
