package com.medimitra.laborder.application;

import com.medimitra.common.contracts.event.LabOrderBookedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.common.security.RequiresConsent;
import com.medimitra.laborder.LabOrderErrorCodes;
import com.medimitra.laborder.application.port.LabCatalogueClient;
import com.medimitra.laborder.application.port.LabCatalogueItem;
import com.medimitra.laborder.application.port.LabOrderRepository;
import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.LabOrderItem;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;

/**
 * Backs {@code POST /lab-orders} and {@code .../cancel}/{@code .../confirm}/{@code .../payment-failed}.
 * {@code book} always checks {@code @RequiresConsent(action = "BOOK_ON_BEHALF")}, same reasoning
 * as Scheduling's {@code BookingService.hold} — one check covers both self-booking and
 * caregiver-booking-on-behalf. Unlike Scheduling, there is no atomic slot to claim (no contention
 * — a lab order never races another caller for the same resource), so {@code confirm} here is
 * simpler: no equivalent of {@code markBooked}/{@code SlotUnavailableException}.
 */
public class LabOrderService {

    private final LabOrderRepository repository;
    private final LabCatalogueClient catalogueClient;
    private final EventPublisher eventPublisher;
    private final ClockProvider clockProvider;
    private final IdGenerator idGenerator;
    private final PaymentVerificationClient paymentVerificationClient;

    public LabOrderService(
            LabOrderRepository repository,
            LabCatalogueClient catalogueClient,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            PaymentVerificationClient paymentVerificationClient) {
        this.repository = repository;
        this.catalogueClient = catalogueClient;
        this.eventPublisher = eventPublisher;
        this.clockProvider = clockProvider;
        this.idGenerator = idGenerator;
        this.paymentVerificationClient = paymentVerificationClient;
    }

    @RequiresConsent(action = "BOOK_ON_BEHALF", patientIdParam = "patientId")
    @Transactional
    public LabOrder book(
            UUID patientId,
            UUID bookedBy,
            UUID labId,
            List<String> testCodes,
            String collectionType,
            Instant collectionAt,
            String preferredMethod,
            Region region) {
        List<LabCatalogueItem> catalogue = catalogueClient.findCatalogue(labId);
        Map<String, LabCatalogueItem> byCode = catalogue.stream().collect(Collectors.toMap(LabCatalogueItem::code, Function.identity()));
        List<LabOrderItem> items = testCodes
                .stream()
                .map(code -> {
                    LabCatalogueItem catalogueItem = byCode.get(code);
                    if (catalogueItem == null) {
                        throw new ResourceNotFoundException(
                                LabOrderErrorCodes.UNKNOWN_TEST_CODE, "no test " + code + " in lab " + labId + "'s catalogue");
                    }
                    return new LabOrderItem(catalogueItem.code(), catalogueItem.name(), catalogueItem.price());
                })
                .toList();
        Money priceSnapshot = items
                .stream()
                .map(LabOrderItem::amount)
                .reduce(Money.zero(items.get(0).amount().currency()), Money::add);

        Instant now = clockProvider.now();
        LabOrder labOrder = LabOrder.book(
                idGenerator.newId(), patientId, bookedBy, labId, items, collectionType, collectionAt, priceSnapshot, preferredMethod, region,
                now);
        repository.save(labOrder);
        eventPublisher.publish(EventEnvelope.<LabOrderBookedV1>builder()
                .eventId(idGenerator.newId())
                .eventType("booked")
                .aggregateType("lab_order")
                .aggregateId(labOrder.id().toString())
                .region(region)
                .occurredAt(now)
                .producer("lab-order")
                .payload(new LabOrderBookedV1(labOrder.id(), patientId, labId, collectionType, collectionAt, now))
                .build());
        return labOrder;
    }

    public LabOrder getLabOrder(UUID labOrderId) {
        return find(labOrderId);
    }

    @Transactional
    public LabOrder cancel(UUID labOrderId, UUID requestingUserId, String reason) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isOwnedBy(requestingUserId)) {
            throw new ConsentRequiredException(LabOrderErrorCodes.NOT_THE_BOOKER, "caller did not book lab order " + labOrderId);
        }
        if (labOrder.isCancelled()) {
            throw new InvalidStateTransitionException(LabOrderErrorCodes.ALREADY_CANCELLED, "lab order " + labOrderId + " is already cancelled");
        }
        LabOrder cancelled = labOrder.cancel(reason, clockProvider.now());
        repository.save(cancelled);
        return cancelled;
    }

    /**
     * README section 10.5's {@code confirm}, called by the booking saga orchestrator after it
     * observes {@code payment.succeeded} — never trusted on the caller's token alone, a real
     * synchronous check against Payment is required first, same reasoning as Scheduling's
     * {@code BookingService.confirm}.
     */
    @Transactional
    public LabOrder confirm(UUID labOrderId, UUID paymentId) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isBooked()) {
            throw new InvalidStateTransitionException(LabOrderErrorCodes.NOT_BOOKED, "lab order " + labOrderId + " is not booked");
        }
        if (!paymentVerificationClient.isCaptured(paymentId, labOrderId)) {
            throw new ConflictException(
                    LabOrderErrorCodes.PAYMENT_NOT_VERIFIED, "payment " + paymentId + " is not a verified capture for lab order " + labOrderId);
        }
        LabOrder confirmed = labOrder.markPaid(clockProvider.now());
        repository.save(confirmed);
        return confirmed;
    }

    /**
     * Called by the booking saga orchestrator on {@code payment.failed} — system-initiated, so
     * unlike {@link #cancel} there is no {@code requestingUserId} to check against
     * {@code bookedBy}. No-op (idempotent) if the lab order is no longer {@code BOOKED}.
     */
    @Transactional
    public LabOrder releaseForFailedPayment(UUID labOrderId, String reason) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isBooked()) {
            return labOrder;
        }
        LabOrder released = labOrder.cancel(reason, clockProvider.now());
        repository.save(released);
        return released;
    }

    /** README section 11.10/12.3: lab staff assigning a phlebotomist/walk-in slot, from either {@code PAID} or (after a rejected sample) {@code RECOLLECTION_NEEDED}. */
    @PreAuthorize("hasRole('LAB_STAFF')")
    @Transactional
    public LabOrder assignCollection(UUID labOrderId, Instant collectionAt) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.canScheduleCollection()) {
            throw new InvalidStateTransitionException(
                    LabOrderErrorCodes.NOT_READY_FOR_COLLECTION, "lab order " + labOrderId + " is not ready for collection scheduling");
        }
        LabOrder scheduled = labOrder.scheduleCollection(collectionAt, clockProvider.now());
        repository.save(scheduled);
        return scheduled;
    }

    /** README section 11.10/12.3: lab staff recording the sample as physically taken. */
    @PreAuthorize("hasRole('LAB_STAFF')")
    @Transactional
    public LabOrder markCollected(UUID labOrderId, String sampleBarcode) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isCollectionScheduled()) {
            throw new InvalidStateTransitionException(
                    LabOrderErrorCodes.NOT_COLLECTION_SCHEDULED, "lab order " + labOrderId + " does not have a scheduled collection");
        }
        LabOrder collected = labOrder.collect(sampleBarcode, clockProvider.now());
        repository.save(collected);
        return collected;
    }

    /** README section 12.3: {@code SAMPLE_COLLECTED --> PROCESSING}, the lab accepting the sample it received in good condition. */
    @PreAuthorize("hasRole('LAB_STAFF')")
    @Transactional
    public LabOrder receiveSample(UUID labOrderId) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isSampleCollected()) {
            throw new InvalidStateTransitionException(LabOrderErrorCodes.NOT_SAMPLE_COLLECTED, "lab order " + labOrderId + " has no collected sample to receive");
        }
        LabOrder processing = labOrder.startProcessing(clockProvider.now());
        repository.save(processing);
        return processing;
    }

    /** README section 11.10/12.3: {@code SAMPLE_COLLECTED --> RECOLLECTION_NEEDED}, the lab rejecting what it received (e.g. hemolyzed, insufficient volume). */
    @PreAuthorize("hasRole('LAB_STAFF')")
    @Transactional
    public LabOrder rejectSample(UUID labOrderId, String reason) {
        LabOrder labOrder = find(labOrderId);
        if (!labOrder.isSampleCollected()) {
            throw new InvalidStateTransitionException(LabOrderErrorCodes.NOT_SAMPLE_COLLECTED, "lab order " + labOrderId + " has no collected sample to reject");
        }
        LabOrder rejected = labOrder.rejectSample(reason, clockProvider.now());
        repository.save(rejected);
        return rejected;
    }

    private LabOrder find(UUID labOrderId) {
        return repository
                .findById(labOrderId)
                .orElseThrow(() -> new ResourceNotFoundException(LabOrderErrorCodes.LAB_ORDER_NOT_FOUND, "no lab order " + labOrderId));
    }
}
