package com.medimitra.providerdirectory.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.providerdirectory.domain.Doctor;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaAppointmentRepositoryTest} in {@code medimitra-scheduling-service} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaDoctorRepositoryTest.TestConfig.class)
class JpaDoctorRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private DoctorJpaRepository jpaRepository;

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaDoctorRepository repository = new JpaDoctorRepository(jpaRepository);
        UUID clinicId = UUID.randomUUID();
        Doctor doctor = Doctor
                .pending(UUID.randomUUID(), Region.IN, Instant.parse("2026-01-05T09:00:00Z"))
                .withProfile(
                        "LIC-1", Set.of("CARDIOLOGY"), Set.of(clinicId), Set.of("en", "hi"), new Money(50000, "INR"),
                        Instant.parse("2026-01-05T09:05:00Z"));
        repository.save(doctor);

        Optional<Doctor> found = repository.findById(doctor.id());

        assertTrue(found.isPresent());
        assertEquals(doctor, found.get());
    }

    @Test
    void saveOverwritesAnExistingDoctorOnVerify() {
        JpaDoctorRepository repository = new JpaDoctorRepository(jpaRepository);
        Doctor doctor = Doctor.pending(UUID.randomUUID(), Region.IN, Instant.parse("2026-01-05T09:00:00Z"));
        repository.save(doctor);

        Doctor verified = doctor.verify(Instant.parse("2026-01-05T09:05:00Z"));
        repository.save(verified);

        Doctor found = repository.findById(doctor.id()).orElseThrow();
        assertEquals(verified, found);
    }

    @Test
    void existsByIdReflectsWhetherTheDoctorHasBeenSaved() {
        JpaDoctorRepository repository = new JpaDoctorRepository(jpaRepository);
        UUID id = UUID.randomUUID();

        assertFalse(repository.existsById(id));

        repository.save(Doctor.pending(id, Region.IN, Instant.parse("2026-01-05T09:00:00Z")));

        assertTrue(repository.existsById(id));
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchDoctorExists() {
        JpaDoctorRepository repository = new JpaDoctorRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }
}
