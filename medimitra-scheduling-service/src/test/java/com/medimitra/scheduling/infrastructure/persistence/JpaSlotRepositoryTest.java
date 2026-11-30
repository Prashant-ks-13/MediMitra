package com.medimitra.scheduling.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.scheduling.domain.Slot;
import java.time.Instant;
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
@ContextConfiguration(classes = JpaSlotRepositoryTest.TestConfig.class)
class JpaSlotRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private SlotJpaRepository jpaRepository;

    @Test
    void findByDoctorIdAndTimeRangeReturnsOnlySlotsFullyWithinTheRange() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID doctorId = UUID.randomUUID();
        Instant day = Instant.parse("2026-01-05T09:00:00Z");
        Slot inRange = Slot.open(UUID.randomUUID(), doctorId, day, day.plusSeconds(1800));
        Slot outOfRange = Slot.open(UUID.randomUUID(), doctorId, day.plusSeconds(90000), day.plusSeconds(91800));
        Slot otherDoctor = Slot.open(UUID.randomUUID(), UUID.randomUUID(), day, day.plusSeconds(1800));
        repository.saveAll(List.of(inRange, outOfRange, otherDoctor));

        List<Slot> found = repository.findByDoctorIdAndTimeRange(doctorId, day, day.plusSeconds(3600));

        assertEquals(1, found.size());
        assertEquals(inRange.id(), found.get(0).id());
    }

    @Test
    void saveAllPersistsEveryField() {
        JpaSlotRepository repository = new JpaSlotRepository(jpaRepository);
        UUID id = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();
        Instant start = Instant.parse("2026-01-05T09:00:00Z");
        Slot slot = Slot.open(id, doctorId, start, start.plusSeconds(1800));
        repository.saveAll(List.of(slot));

        List<Slot> found = repository.findByDoctorIdAndTimeRange(doctorId, start, start.plusSeconds(1800));

        assertEquals(1, found.size());
        assertEquals(slot, found.get(0));
        assertTrue(found.get(0).holdId() == null);
    }
}
