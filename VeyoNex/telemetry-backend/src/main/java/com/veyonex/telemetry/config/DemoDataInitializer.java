package com.veyonex.telemetry.config;

import com.veyonex.telemetry.entity.DriverBehavior;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.repository.DriverBehaviorRepository;
import com.veyonex.telemetry.repository.TelemetryRepository;
import com.veyonex.telemetry.repository.TripRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "app.seed.demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    @Bean
    @Order(2)
    CommandLineRunner seedDemoTelemetry(
            TelemetryRepository telemetryRepository,
            DriverBehaviorRepository driverBehaviorRepository,
            TripRepository tripRepository) {

        return args -> {
            if (telemetryRepository.count() > 0) {
                log.debug("Telemetry table already populated; skipping demo data seeding");
                return;
            }

            LocalDateTime now = LocalDateTime.now();

            List<Telemetry> samples = List.of(
                    buildTelemetry(101L, 62.5, 91.2, 68.0, 18.5204, 73.8567, 2650, 12450.3, 12.7, 42.0, now.minusMinutes(15)),
                    buildTelemetry(101L, 74.0, 95.8, 66.8, 18.5250, 73.8612, 3100, 12458.1, 12.6, 40.5, now.minusMinutes(5)),
                    buildTelemetry(102L, 88.0, 102.4, 42.5, 18.5310, 73.8680, 4150, 21340.7, 12.4, 36.0, now.minusMinutes(12)),
                    buildTelemetry(102L, 95.2, 106.1, 40.1, 18.5365, 73.8725, 4850, 21349.2, 12.2, 34.5, now.minusMinutes(3)),
                    buildTelemetry(103L, 0.0, 82.0, 14.0, 18.5150, 73.8490, 850, 8920.0, 12.5, 38.0, now.minusMinutes(2))
            );
            telemetryRepository.saveAll(samples);

            seedBehaviorIfMissing(driverBehaviorRepository, 101L, 0, 1, 2, 93);
            seedBehaviorIfMissing(driverBehaviorRepository, 102L, 4, 3, 5, 61);
            seedBehaviorIfMissing(driverBehaviorRepository, 103L, 1, 0, 1, 93);

            if (tripRepository.count() == 0) {
                Trip demoTrip = new Trip();
                demoTrip.setVehicleId(101L);
                demoTrip.setTotalDistance(7.8);
                demoTrip.setAverageSpeed(68.3);
                demoTrip.setMaxSpeed(74.0);
                demoTrip.setTripDurationSeconds(600L);
                demoTrip.setStartLatitude(18.5204);
                demoTrip.setStartLongitude(73.8567);
                demoTrip.setEndLatitude(18.5250);
                demoTrip.setEndLongitude(73.8612);
                demoTrip.setActive(false);
                demoTrip.setStartTime(now.minusMinutes(15));
                demoTrip.setEndTime(now.minusMinutes(5));
                demoTrip.setSpeedSum(136.5);
                demoTrip.setSpeedCount(2);
                demoTrip.setPreviousLatitude(18.5250);
                demoTrip.setPreviousLongitude(73.8612);
                tripRepository.save(demoTrip);
            }

            log.info("Seeded {} demo telemetry records for vehicles 101-103", samples.size());
        };
    }

    private void seedBehaviorIfMissing(
            DriverBehaviorRepository repository,
            Long vehicleId,
            int overspeed,
            int harshBraking,
            int rapidAccel,
            int safetyScore) {

        if (repository.findByVehicleId(vehicleId).isPresent()) {
            return;
        }

        DriverBehavior behavior = new DriverBehavior();
        behavior.setVehicleId(vehicleId);
        behavior.setOverspeedCount(overspeed);
        behavior.setHarshBrakingCount(harshBraking);
        behavior.setRapidAccelerationCount(rapidAccel);
        behavior.setSafetyScore(safetyScore);
        repository.save(behavior);
    }

    private Telemetry buildTelemetry(
            Long vehicleId,
            double speed,
            double engineTemp,
            double fuelLevel,
            double lat,
            double lon,
            int rpm,
            double odometer,
            double batteryVoltage,
            double oilPressure,
            LocalDateTime recordedAt) {

        Telemetry t = new Telemetry();
        t.setVehicleId(vehicleId);
        t.setSpeed(speed);
        t.setEngineTemp(engineTemp);
        t.setFuelLevel(fuelLevel);
        t.setLatitude(lat);
        t.setLongitude(lon);
        t.setRpm(rpm);
        t.setOdometer(odometer);
        t.setBatteryVoltage(batteryVoltage);
        t.setOilPressure(oilPressure);
        t.setRecordedAt(recordedAt);
        return t;
    }
}
