package com.medimitra.providerdirectory.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.contracts.PageResponse;
import com.medimitra.common.core.Region;
import com.medimitra.providerdirectory.application.port.DoctorCard;
import com.medimitra.providerdirectory.application.port.DoctorSearchQuery;
import com.medimitra.providerdirectory.application.port.LabCard;
import com.medimitra.providerdirectory.application.port.LabSearchQuery;
import com.medimitra.providerdirectory.domain.Clinic;
import com.medimitra.providerdirectory.domain.Doctor;
import com.medimitra.providerdirectory.domain.Lab;
import java.time.Instant;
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
@ContextConfiguration(classes = JpaSearchIndexAdapterTest.TestConfig.class)
class JpaSearchIndexAdapterTest {

    @SpringBootApplication
    static class TestConfig {
    }

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    @Autowired
    private DoctorJpaRepository doctorJpaRepository;

    @Autowired
    private ClinicJpaRepository clinicJpaRepository;

    @Autowired
    private LabJpaRepository labJpaRepository;

    private JpaSearchIndexAdapter adapter() {
        return new JpaSearchIndexAdapter(doctorJpaRepository, clinicJpaRepository, labJpaRepository);
    }

    private void saveClinic(UUID id, String city) {
        new JpaClinicRepository(clinicJpaRepository).save(Clinic.create(id, "Some Clinic", city, null, NOW));
    }

    private void saveDoctor(Doctor doctor) {
        new JpaDoctorRepository(doctorJpaRepository).save(doctor);
    }

    @Test
    void searchDoctorsOnlyReturnsVerifiedDoctorsMatchingSpecialtyAndCity() {
        UUID mumbaiClinic = UUID.randomUUID();
        saveClinic(mumbaiClinic, "Mumbai");
        Doctor verifiedCardiologist = Doctor
                .pending(UUID.randomUUID(), Region.IN, NOW)
                .withProfile("LIC-1", Set.of("CARDIOLOGY"), Set.of(mumbaiClinic), Set.of("en"), null, NOW)
                .verify(NOW);
        Doctor pendingCardiologist = Doctor
                .pending(UUID.randomUUID(), Region.IN, NOW)
                .withProfile("LIC-2", Set.of("CARDIOLOGY"), Set.of(mumbaiClinic), Set.of("en"), null, NOW);
        Doctor verifiedDermatologistElsewhere = Doctor
                .pending(UUID.randomUUID(), Region.IN, NOW)
                .withProfile("LIC-3", Set.of("DERMATOLOGY"), Set.of(UUID.randomUUID()), Set.of("en"), null, NOW)
                .verify(NOW);
        saveDoctor(verifiedCardiologist);
        saveDoctor(pendingCardiologist);
        saveDoctor(verifiedDermatologistElsewhere);

        PageResponse<DoctorCard> result = adapter().searchDoctors(new DoctorSearchQuery("CARDIOLOGY", "Mumbai", 0, 20));

        assertEquals(1, result.content().size());
        assertEquals(verifiedCardiologist.id(), result.content().get(0).id());
    }

    @Test
    void searchLabsFiltersByCity() {
        Lab mumbaiLab = Lab.create(UUID.randomUUID(), "Metropolis Labs", "Mumbai", null, "NABL", true, null, NOW);
        Lab delhiLab = Lab.create(UUID.randomUUID(), "Capital Labs", "Delhi", null, "NABL", false, null, NOW);
        new JpaLabRepository(labJpaRepository).save(mumbaiLab);
        new JpaLabRepository(labJpaRepository).save(delhiLab);

        PageResponse<LabCard> result = adapter().searchLabs(new LabSearchQuery("Mumbai", 0, 20));

        assertEquals(1, result.content().size());
        assertTrue(result.content().stream().anyMatch(card -> card.id().equals(mumbaiLab.id())));
    }
}
