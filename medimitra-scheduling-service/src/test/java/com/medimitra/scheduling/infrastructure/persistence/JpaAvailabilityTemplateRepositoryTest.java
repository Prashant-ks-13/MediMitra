package com.medimitra.scheduling.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.scheduling.domain.AvailabilityTemplate;
import com.medimitra.scheduling.domain.WeeklyWindow;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as patient-profile-service's {@code JpaPatientRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaAvailabilityTemplateRepositoryTest.TestConfig.class)
class JpaAvailabilityTemplateRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private AvailabilityTemplateJpaRepository jpaRepository;

    @Test
    void isEmptyWhenNothingWasEverSaved() {
        JpaAvailabilityTemplateRepository repository = new JpaAvailabilityTemplateRepository(jpaRepository);

        assertTrue(repository.findByDoctorId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void roundTripsWindowsSlotMinutesAndZone() {
        JpaAvailabilityTemplateRepository repository = new JpaAvailabilityTemplateRepository(jpaRepository);
        UUID doctorId = UUID.randomUUID();
        AvailabilityTemplate template = new AvailabilityTemplate(
                doctorId,
                List.of(
                        new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)),
                        new WeeklyWindow(DayOfWeek.WEDNESDAY, LocalTime.of(10, 0), LocalTime.of(14, 0))),
                20, ZoneId.of("Asia/Kolkata"));
        repository.save(template);

        AvailabilityTemplate found = repository.findByDoctorId(doctorId).orElseThrow();

        assertEquals(2, found.windows().size());
        assertEquals(20, found.slotMinutes());
        assertEquals(ZoneId.of("Asia/Kolkata"), found.zone());
    }

    @Test
    void savingAgainReplacesThePreviousWindows() {
        JpaAvailabilityTemplateRepository repository = new JpaAvailabilityTemplateRepository(jpaRepository);
        UUID doctorId = UUID.randomUUID();
        repository.save(new AvailabilityTemplate(
                doctorId, List.of(new WeeklyWindow(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))), 20, ZoneId.of("UTC")));

        repository.save(new AvailabilityTemplate(doctorId, List.of(), 30, ZoneId.of("UTC")));

        AvailabilityTemplate found = repository.findByDoctorId(doctorId).orElseThrow();
        assertTrue(found.windows().isEmpty());
        assertEquals(30, found.slotMinutes());
    }
}
