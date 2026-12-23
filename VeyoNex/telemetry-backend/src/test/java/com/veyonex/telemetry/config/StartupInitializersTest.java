package com.veyonex.telemetry.config;

import com.veyonex.telemetry.entity.DriverBehavior;
import com.veyonex.telemetry.entity.RegistrationStatus;
import com.veyonex.telemetry.entity.Telemetry;
import com.veyonex.telemetry.entity.Trip;
import com.veyonex.telemetry.entity.User;
import com.veyonex.telemetry.repository.DriverBehaviorRepository;
import com.veyonex.telemetry.repository.TelemetryRepository;
import com.veyonex.telemetry.repository.TripRepository;
import com.veyonex.telemetry.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StartupInitializersTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TelemetryRepository telemetryRepository;
    @Mock
    private DriverBehaviorRepository driverBehaviorRepository;
    @Mock
    private TripRepository tripRepository;

    @Test
    void adminInitializerSeedsApprovedAdminOnEmptyDatabase() throws Exception {
        when(userRepository.findByUsername("admin")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("admin123")).thenReturn("encoded-pass");

        AdminInitializer initializer = new AdminInitializer();
        CommandLineRunner runner = initializer.createOrUpdateAdmin(
                userRepository, passwordEncoder, "admin", "admin123", "admin@veyonex.com");
        runner.run();

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());

        User saved = captor.getValue();
        assertEquals("admin", saved.getUsername());
        assertEquals("encoded-pass", saved.getPassword());
        assertEquals("ADMIN", saved.getRole());
        assertEquals(RegistrationStatus.APPROVED, saved.getRegistrationStatus());
        assertEquals("admin@veyonex.com", saved.getEmail());
    }

    @Test
    void adminInitializerIsIdempotentOnRerun() throws Exception {
        User existing = new User();
        existing.setUsername("admin");
        existing.setPassword("custom-existing-hash");
        existing.setRole("ADMIN");
        existing.setRegistrationStatus(RegistrationStatus.APPROVED);

        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(existing));

        AdminInitializer initializer = new AdminInitializer();
        CommandLineRunner runner = initializer.createOrUpdateAdmin(
                userRepository, passwordEncoder, "admin", "new-ignored-pass", "admin@veyonex.com");
        runner.run();

        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void demoDataInitializerSeedsOnceAndSkipsWhenPopulated() throws Exception {
        when(telemetryRepository.count()).thenReturn(0L);
        when(driverBehaviorRepository.findByVehicleId(anyLong())).thenReturn(Optional.empty());
        when(tripRepository.count()).thenReturn(0L);

        DemoDataInitializer initializer = new DemoDataInitializer();
        CommandLineRunner runner = initializer.seedDemoTelemetry(
                telemetryRepository, driverBehaviorRepository, tripRepository);
        runner.run();

        verify(telemetryRepository).saveAll(any(List.class));
        verify(driverBehaviorRepository, times(3)).save(any(DriverBehavior.class));
        verify(tripRepository).save(any(Trip.class));

        reset(telemetryRepository, driverBehaviorRepository, tripRepository);
        when(telemetryRepository.count()).thenReturn(5L);
        runner.run();

        verify(telemetryRepository, never()).saveAll(any());
        verifyNoInteractions(driverBehaviorRepository, tripRepository);
    }
}
