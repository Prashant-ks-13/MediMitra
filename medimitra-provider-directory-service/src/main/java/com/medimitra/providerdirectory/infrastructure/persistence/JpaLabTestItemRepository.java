package com.medimitra.providerdirectory.infrastructure.persistence;

import com.medimitra.common.core.Money;
import com.medimitra.providerdirectory.application.port.LabTestItemRepository;
import com.medimitra.providerdirectory.domain.LabPanel;
import com.medimitra.providerdirectory.domain.LabTest;
import com.medimitra.providerdirectory.domain.LabTestItem;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's sealed {@link LabTestItem} and the package-private JPA
 * entity. Self-registering via {@code @Repository}. {@code findAllByLabId} resolves each
 * {@code PANEL} row's stored test codes against the {@code TEST} rows loaded in the same lab's
 * batch — a code that no longer resolves (shouldn't happen since codes are never deleted, but
 * defensively) is silently dropped from that panel rather than failing the whole listing.
 */
@Repository
public class JpaLabTestItemRepository implements LabTestItemRepository {

    private static final String TEST_TYPE = "TEST";
    private static final String PANEL_TYPE = "PANEL";

    private final LabTestItemJpaRepository jpaRepository;

    public JpaLabTestItemRepository(LabTestItemJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public boolean existsByLabIdAndCode(UUID labId, String code) {
        return jpaRepository.existsByLabIdAndCode(labId, code);
    }

    @Override
    public Optional<LabTest> findTestByLabIdAndCode(UUID labId, String code) {
        return jpaRepository.findByLabIdAndCodeAndType(labId, code, TEST_TYPE).map(JpaLabTestItemRepository::toLabTest);
    }

    @Override
    public List<LabTestItem> findAllByLabId(UUID labId) {
        List<LabTestItemJpaEntity> entities = jpaRepository.findAllByLabId(labId);
        Map<String, LabTest> testsByCode = entities
                .stream()
                .filter(e -> TEST_TYPE.equals(e.getType()))
                .collect(Collectors.toMap(LabTestItemJpaEntity::getCode, JpaLabTestItemRepository::toLabTest));

        List<LabTestItem> items = new ArrayList<>();
        for (LabTestItemJpaEntity entity : entities) {
            if (TEST_TYPE.equals(entity.getType())) {
                items.add(testsByCode.get(entity.getCode()));
            } else {
                List<LabTest> tests = entity.getTestCodes().stream().map(testsByCode::get).filter(java.util.Objects::nonNull).toList();
                items.add(new LabPanel(
                        entity.getLabId(), entity.getCode(), entity.getName(), tests, new Money(entity.getAmountMinor(), entity.getCurrency())));
            }
        }
        return items;
    }

    @Override
    public void save(LabTestItem item) {
        switch (item) {
            case LabTest test -> jpaRepository.save(new LabTestItemJpaEntity(
                    UUID.randomUUID(), test.labId(), test.code(), test.name(), TEST_TYPE, test.amount().amountMinor(),
                    test.amount().currency(), List.of()));
            case LabPanel panel -> jpaRepository.save(new LabTestItemJpaEntity(
                    UUID.randomUUID(), panel.labId(), panel.code(), panel.name(), PANEL_TYPE, panel.discount().amountMinor(),
                    panel.discount().currency(), panel.tests().stream().map(LabTest::code).toList()));
        }
    }

    private static LabTest toLabTest(LabTestItemJpaEntity entity) {
        return new LabTest(entity.getLabId(), entity.getCode(), entity.getName(), new Money(entity.getAmountMinor(), entity.getCurrency()));
    }
}
