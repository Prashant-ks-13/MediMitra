package com.medimitra.laborder.infrastructure.persistence;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.laborder.application.port.LabOrderRepository;
import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.LabOrderItem;
import com.medimitra.laborder.domain.LabOrderStatus;
import com.medimitra.laborder.domain.ResultFlag;
import com.medimitra.laborder.domain.ResultLine;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/**
 * Adapter: translates between the domain's {@link LabOrder} and the package-private JPA entity.
 * Self-registering via {@code @Repository} rather than an explicit {@code @Bean} in {@code config}
 * — same reasoning as {@code JpaAppointmentRepository} in {@code medimitra-scheduling-service}.
 */
@Repository
public class JpaLabOrderRepository implements LabOrderRepository {

    private final LabOrderJpaRepository jpaRepository;

    public JpaLabOrderRepository(LabOrderJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<LabOrder> findById(UUID id) {
        return jpaRepository.findById(id).map(JpaLabOrderRepository::toDomain);
    }

    @Override
    public void save(LabOrder labOrder) {
        List<LabOrderItemEmbeddable> items = labOrder
                .items()
                .stream()
                .map(item -> new LabOrderItemEmbeddable(item.testCode(), item.name(), item.amount().amountMinor(), item.amount().currency()))
                .toList();
        List<ResultLineEmbeddable> results = labOrder
                .results()
                .stream()
                .map(line -> new ResultLineEmbeddable(
                        line.observationId(), line.testCode(), line.value(), line.unit(), line.referenceRange(), line.flag().name()))
                .toList();
        jpaRepository.save(new LabOrderJpaEntity(
                labOrder.id(), labOrder.patientId(), labOrder.bookedBy(), labOrder.labId(), items, labOrder.collectionType(),
                labOrder.collectionAt(), labOrder.priceSnapshot().amountMinor(), labOrder.priceSnapshot().currency(),
                labOrder.preferredMethod(), labOrder.region().name(), labOrder.status().name(), labOrder.cancelledReason(),
                labOrder.sampleBarcode(), labOrder.rejectionReason(), results, labOrder.lastAmendmentReason(), labOrder.createdAt(),
                labOrder.updatedAt()));
    }

    private static LabOrder toDomain(LabOrderJpaEntity entity) {
        List<LabOrderItem> items = entity
                .getItems()
                .stream()
                .map(item -> new LabOrderItem(item.getTestCode(), item.getName(), new Money(item.getAmountMinor(), item.getCurrency())))
                .toList();
        List<ResultLine> results = entity
                .getResults()
                .stream()
                .map(line -> new ResultLine(
                        line.getObservationId(), line.getTestCode(), line.getValue(), line.getUnit(), line.getReferenceRange(),
                        ResultFlag.valueOf(line.getFlag())))
                .toList();
        return new LabOrder(
                entity.getId(), entity.getPatientId(), entity.getBookedBy(), entity.getLabId(), items, entity.getCollectionType(),
                entity.getCollectionAt(), new Money(entity.getPriceSnapshotMinor(), entity.getPriceSnapshotCurrency()),
                entity.getPreferredMethod(), Region.valueOf(entity.getRegion()), LabOrderStatus.valueOf(entity.getStatus()),
                entity.getCancelledReason(), entity.getSampleBarcode(), entity.getRejectionReason(), results, entity.getLastAmendmentReason(),
                entity.getCreatedAt(), entity.getUpdatedAt());
    }
}
