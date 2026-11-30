package com.medimitra.medicalrecords.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import com.medimitra.medicalrecords.domain.RecordVersion;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

/** Same isolation technique as {@code JpaEncounterRepositoryTest} — see that class's Javadoc for why. */
@DataJpaTest
@ActiveProfiles("test")
@ContextConfiguration(classes = JpaRecordVersionRepositoryTest.TestConfig.class)
class JpaRecordVersionRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private RecordVersionJpaRepository jpaRepository;

    @Test
    void savesASnapshotWithoutError() {
        JpaRecordVersionRepository repository = new JpaRecordVersionRepository(jpaRepository);
        RecordVersion version = RecordVersion.snapshot(
                UUID.randomUUID(), "observation", UUID.randomUUID(), "{\"value\":5.5}", UUID.randomUUID(), "transcription error", Instant.now());

        assertDoesNotThrow(() -> repository.save(version));
    }
}
