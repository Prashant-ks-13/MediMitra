package com.medimitra.laborder.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.LabOrderItem;
import com.medimitra.laborder.domain.ResultFlag;
import com.medimitra.laborder.domain.ResultLine;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
@ContextConfiguration(classes = JpaLabOrderRepositoryTest.TestConfig.class)
class JpaLabOrderRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private LabOrderJpaRepository jpaRepository;

    private LabOrder newLabOrder(UUID id) {
        List<LabOrderItem> items = List.of(new LabOrderItem("CBC", "Complete Blood Count", new Money(5000, "INR")));
        return LabOrder.book(
                id, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), items, "HOME", Instant.parse("2026-01-06T09:00:00Z"),
                new Money(5000, "INR"), "UPI", Region.IN, Instant.parse("2026-01-05T09:00:00Z"));
    }

    @Test
    void savePersistsEveryFieldAndFindByIdReturnsIt() {
        JpaLabOrderRepository repository = new JpaLabOrderRepository(jpaRepository);
        LabOrder labOrder = newLabOrder(UUID.randomUUID());
        repository.save(labOrder);

        Optional<LabOrder> found = repository.findById(labOrder.id());

        assertTrue(found.isPresent());
        assertEquals(labOrder, found.get());
    }

    @Test
    void saveOverwritesAnExistingLabOrderOnMarkPaid() {
        JpaLabOrderRepository repository = new JpaLabOrderRepository(jpaRepository);
        LabOrder labOrder = newLabOrder(UUID.randomUUID());
        repository.save(labOrder);

        LabOrder paid = labOrder.markPaid(Instant.parse("2026-01-05T09:05:00Z"));
        repository.save(paid);

        LabOrder found = repository.findById(labOrder.id()).orElseThrow();
        assertEquals(paid, found);
    }

    @Test
    void savePersistsResultsAndLastAmendmentReasonOnAmend() {
        JpaLabOrderRepository repository = new JpaLabOrderRepository(jpaRepository);
        LabOrder labOrder = newLabOrder(UUID.randomUUID());
        repository.save(labOrder);
        List<ResultLine> original = List.of(new ResultLine(UUID.randomUUID(), "CBC", 13.5, "g/dL", "12.0-15.5", ResultFlag.NORMAL));
        LabOrder published = labOrder.publishResults(original, Instant.parse("2026-01-05T09:10:00Z"));
        repository.save(published);
        List<ResultLine> corrected =
                List.of(new ResultLine(original.get(0).observationId(), "CBC", 11.0, "g/dL", "12.0-15.5", ResultFlag.LOW));
        LabOrder amended = published.amendResults(corrected, "transcription error", Instant.parse("2026-01-05T09:15:00Z"));
        repository.save(amended);

        LabOrder found = repository.findById(labOrder.id()).orElseThrow();

        assertEquals(amended, found);
    }

    @Test
    void findByIdReturnsEmptyWhenNoSuchLabOrderExists() {
        JpaLabOrderRepository repository = new JpaLabOrderRepository(jpaRepository);

        assertFalse(repository.findById(UUID.randomUUID()).isPresent());
    }
}
