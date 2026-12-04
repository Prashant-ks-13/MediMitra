package com.medimitra.providerdirectory.infrastructure.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.core.Money;
import com.medimitra.providerdirectory.domain.LabPanel;
import com.medimitra.providerdirectory.domain.LabTest;
import com.medimitra.providerdirectory.domain.LabTestItem;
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
@ContextConfiguration(classes = JpaLabTestItemRepositoryTest.TestConfig.class)
class JpaLabTestItemRepositoryTest {

    @SpringBootApplication
    static class TestConfig {
    }

    @Autowired
    private LabTestItemJpaRepository jpaRepository;

    @Test
    void savePersistsATestAndFindTestByLabIdAndCodeReturnsIt() {
        JpaLabTestItemRepository repository = new JpaLabTestItemRepository(jpaRepository);
        UUID labId = UUID.randomUUID();
        LabTest test = new LabTest(labId, "CBC", "Complete Blood Count", new Money(5000, "INR"));
        repository.save(test);

        Optional<LabTest> found = repository.findTestByLabIdAndCode(labId, "CBC");

        assertTrue(found.isPresent());
        assertEquals(test, found.get());
    }

    @Test
    void existsByLabIdAndCodeReflectsWhetherAnItemHasBeenSaved() {
        JpaLabTestItemRepository repository = new JpaLabTestItemRepository(jpaRepository);
        UUID labId = UUID.randomUUID();

        assertFalse(repository.existsByLabIdAndCode(labId, "CBC"));

        repository.save(new LabTest(labId, "CBC", "Complete Blood Count", new Money(5000, "INR")));

        assertTrue(repository.existsByLabIdAndCode(labId, "CBC"));
    }

    @Test
    void findAllByLabIdResolvesAPanelsTestsAgainstItsSiblingTests() {
        JpaLabTestItemRepository repository = new JpaLabTestItemRepository(jpaRepository);
        UUID labId = UUID.randomUUID();
        LabTest cbc = new LabTest(labId, "CBC", "Complete Blood Count", new Money(5000, "INR"));
        repository.save(cbc);
        LabPanel panel = new LabPanel(labId, "BASIC", "Basic Panel", List.of(cbc), new Money(500, "INR"));
        repository.save(panel);

        List<LabTestItem> items = repository.findAllByLabId(labId);

        assertEquals(2, items.size());
        assertTrue(items.contains(cbc));
        assertTrue(items.contains(panel));
    }

    @Test
    void findTestByLabIdAndCodeReturnsEmptyWhenNoSuchTestExists() {
        JpaLabTestItemRepository repository = new JpaLabTestItemRepository(jpaRepository);

        assertFalse(repository.findTestByLabIdAndCode(UUID.randomUUID(), "MISSING").isPresent());
    }
}
