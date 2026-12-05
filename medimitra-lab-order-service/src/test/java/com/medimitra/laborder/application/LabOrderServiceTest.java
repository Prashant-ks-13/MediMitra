package com.medimitra.laborder.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.RandomIdGenerator;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.SystemClockProvider;
import com.medimitra.common.core.exception.ConflictException;
import com.medimitra.common.core.exception.ConsentRequiredException;
import com.medimitra.common.core.exception.InvalidStateTransitionException;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.laborder.application.port.LabCatalogueClient;
import com.medimitra.laborder.application.port.LabCatalogueItem;
import com.medimitra.laborder.application.port.LabOrderRepository;
import com.medimitra.laborder.domain.LabOrder;
import com.medimitra.laborder.domain.LabOrderStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test of the business logic only — {@code @RequiresConsent} is Spring AOP and never
 * fires on a directly-{@code new}-ed instance.
 */
class LabOrderServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    private final SystemClockProvider clockProvider = new SystemClockProvider(Clock.fixed(NOW, ZoneOffset.UTC));

    private LabOrderService service(LabOrderRepository repository, LabCatalogueClient catalogueClient, EventPublisher eventPublisher) {
        return service(repository, catalogueClient, eventPublisher, mock(PaymentVerificationClient.class));
    }

    private LabOrderService service(
            LabOrderRepository repository,
            LabCatalogueClient catalogueClient,
            EventPublisher eventPublisher,
            PaymentVerificationClient paymentVerificationClient) {
        return new LabOrderService(repository, catalogueClient, eventPublisher, clockProvider, new RandomIdGenerator(), paymentVerificationClient);
    }

    private LabOrder bookedLabOrder(UUID id, UUID bookedBy) {
        return LabOrder.book(
                id, bookedBy, bookedBy, UUID.randomUUID(), List.of(), "HOME", null, new Money(5000, "INR"), null, Region.IN,
                NOW.minusSeconds(60));
    }

    @Test
    void bookResolvesItemsFromTheCatalogueAndSavesTheOrder() {
        UUID labId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        LabCatalogueClient catalogueClient = mock(LabCatalogueClient.class);
        when(catalogueClient.findCatalogue(labId))
                .thenReturn(List.of(new LabCatalogueItem("CBC", "Complete Blood Count", new Money(5000, "INR"))));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        EventPublisher eventPublisher = mock(EventPublisher.class);
        LabOrderService service = service(repository, catalogueClient, eventPublisher);

        LabOrder labOrder = service.book(patientId, patientId, labId, List.of("CBC"), "HOME", NOW.plusSeconds(3600), "UPI", Region.IN);

        assertEquals(new Money(5000, "INR"), labOrder.priceSnapshot());
        assertEquals(LabOrderStatus.BOOKED, labOrder.status());
        verify(repository).save(labOrder);
        verify(eventPublisher).publish(any(EventEnvelope.class));
    }

    @Test
    void bookRejectsAnUnknownTestCode() {
        UUID labId = UUID.randomUUID();
        LabCatalogueClient catalogueClient = mock(LabCatalogueClient.class);
        when(catalogueClient.findCatalogue(labId)).thenReturn(List.of());
        LabOrderService service = service(mock(LabOrderRepository.class), catalogueClient, mock(EventPublisher.class));

        assertThrows(
                ResourceNotFoundException.class,
                () -> service.book(UUID.randomUUID(), UUID.randomUUID(), labId, List.of("MISSING"), "HOME", null, null, Region.IN));
    }

    @Test
    void getLabOrderRejectsWhenNoSuchLabOrderExists() {
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(any())).thenReturn(Optional.empty());
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(ResourceNotFoundException.class, () -> service.getLabOrder(UUID.randomUUID()));
    }

    @Test
    void cancelReleasesAndMarksTheOrderCancelled() {
        UUID id = UUID.randomUUID();
        UUID bookedBy = UUID.randomUUID();
        LabOrder labOrder = bookedLabOrder(id, bookedBy);
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(labOrder));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder cancelled = service.cancel(id, bookedBy, "changed my mind");

        assertEquals(LabOrderStatus.CANCELLED, cancelled.status());
        verify(repository).save(cancelled);
    }

    @Test
    void cancelRejectsWhenTheCallerDidNotBookTheOrder() {
        UUID id = UUID.randomUUID();
        LabOrder labOrder = bookedLabOrder(id, UUID.randomUUID());
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(labOrder));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(ConsentRequiredException.class, () -> service.cancel(id, UUID.randomUUID(), "not mine"));
    }

    @Test
    void cancelRejectsWhenAlreadyCancelled() {
        UUID id = UUID.randomUUID();
        UUID bookedBy = UUID.randomUUID();
        LabOrder cancelled = bookedLabOrder(id, bookedBy).cancel("already gone", NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(cancelled));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.cancel(id, bookedBy, "again"));
    }

    @Test
    void confirmVerifiesPaymentAndMarksPaid() {
        UUID id = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        LabOrder labOrder = bookedLabOrder(id, UUID.randomUUID());
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(labOrder));
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        when(paymentVerificationClient.isCaptured(paymentId, id)).thenReturn(true);
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class), paymentVerificationClient);

        LabOrder confirmed = service.confirm(id, paymentId);

        assertEquals(LabOrderStatus.PAID, confirmed.status());
        verify(repository).save(confirmed);
    }

    @Test
    void confirmRejectsWhenPaymentIsNotVerified() {
        UUID id = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        LabOrder labOrder = bookedLabOrder(id, UUID.randomUUID());
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(labOrder));
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        when(paymentVerificationClient.isCaptured(paymentId, id)).thenReturn(false);
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class), paymentVerificationClient);

        assertThrows(ConflictException.class, () -> service.confirm(id, paymentId));
    }

    @Test
    void confirmRejectsWhenNotBooked() {
        UUID id = UUID.randomUUID();
        LabOrder cancelled = bookedLabOrder(id, UUID.randomUUID()).cancel("changed my mind", NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(cancelled));
        PaymentVerificationClient paymentVerificationClient = mock(PaymentVerificationClient.class);
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class), paymentVerificationClient);

        assertThrows(InvalidStateTransitionException.class, () -> service.confirm(id, UUID.randomUUID()));
        verify(paymentVerificationClient, never()).isCaptured(any(), any());
    }

    @Test
    void releaseForFailedPaymentCancelsABookedOrder() {
        UUID id = UUID.randomUUID();
        LabOrder labOrder = bookedLabOrder(id, UUID.randomUUID());
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(labOrder));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder released = service.releaseForFailedPayment(id, "PAYMENT_FAILED");

        assertEquals(LabOrderStatus.CANCELLED, released.status());
        verify(repository).save(released);
    }

    @Test
    void assignCollectionMovesToCollectionScheduled() {
        UUID id = UUID.randomUUID();
        LabOrder paid = bookedLabOrder(id, UUID.randomUUID()).markPaid(NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(paid));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder scheduled = service.assignCollection(id, NOW.plusSeconds(3600));

        assertEquals(LabOrderStatus.COLLECTION_SCHEDULED, scheduled.status());
        assertEquals(NOW.plusSeconds(3600), scheduled.collectionAt());
        verify(repository).save(scheduled);
    }

    @Test
    void assignCollectionRejectsWhenNotPaidOrRecollectionNeeded() {
        UUID id = UUID.randomUUID();
        LabOrder booked = bookedLabOrder(id, UUID.randomUUID());
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(booked));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.assignCollection(id, NOW.plusSeconds(3600)));
    }

    @Test
    void markCollectedMovesToSampleCollected() {
        UUID id = UUID.randomUUID();
        LabOrder scheduled = bookedLabOrder(id, UUID.randomUUID()).markPaid(NOW.minusSeconds(60)).scheduleCollection(NOW, NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(scheduled));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder collected = service.markCollected(id, "BC-1");

        assertEquals(LabOrderStatus.SAMPLE_COLLECTED, collected.status());
        assertEquals("BC-1", collected.sampleBarcode());
        verify(repository).save(collected);
    }

    @Test
    void markCollectedRejectsWhenNoCollectionIsScheduled() {
        UUID id = UUID.randomUUID();
        LabOrder paid = bookedLabOrder(id, UUID.randomUUID()).markPaid(NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(paid));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.markCollected(id, "BC-1"));
    }

    @Test
    void receiveSampleMovesToProcessing() {
        UUID id = UUID.randomUUID();
        LabOrder collected = bookedLabOrder(id, UUID.randomUUID())
                .markPaid(NOW.minusSeconds(90))
                .scheduleCollection(NOW, NOW.minusSeconds(60))
                .collect("BC-1", NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(collected));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder processing = service.receiveSample(id);

        assertEquals(LabOrderStatus.PROCESSING, processing.status());
        verify(repository).save(processing);
    }

    @Test
    void receiveSampleRejectsWhenNoSampleIsCollected() {
        UUID id = UUID.randomUUID();
        LabOrder scheduled = bookedLabOrder(id, UUID.randomUUID()).markPaid(NOW.minusSeconds(60)).scheduleCollection(NOW, NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(scheduled));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.receiveSample(id));
    }

    @Test
    void rejectSampleMovesToRecollectionNeeded() {
        UUID id = UUID.randomUUID();
        LabOrder collected = bookedLabOrder(id, UUID.randomUUID())
                .markPaid(NOW.minusSeconds(90))
                .scheduleCollection(NOW, NOW.minusSeconds(60))
                .collect("BC-1", NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(collected));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder rejected = service.rejectSample(id, "hemolyzed");

        assertEquals(LabOrderStatus.RECOLLECTION_NEEDED, rejected.status());
        assertEquals("hemolyzed", rejected.rejectionReason());
        verify(repository).save(rejected);
    }

    @Test
    void rejectSampleRejectsWhenNoSampleIsCollected() {
        UUID id = UUID.randomUUID();
        LabOrder paid = bookedLabOrder(id, UUID.randomUUID()).markPaid(NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(paid));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        assertThrows(InvalidStateTransitionException.class, () -> service.rejectSample(id, "hemolyzed"));
    }

    @Test
    void releaseForFailedPaymentIsANoOpWhenNotBooked() {
        UUID id = UUID.randomUUID();
        LabOrder paid = bookedLabOrder(id, UUID.randomUUID()).markPaid(NOW.minusSeconds(30));
        LabOrderRepository repository = mock(LabOrderRepository.class);
        when(repository.findById(id)).thenReturn(Optional.of(paid));
        LabOrderService service = service(repository, mock(LabCatalogueClient.class), mock(EventPublisher.class));

        LabOrder result = service.releaseForFailedPayment(id, "PAYMENT_FAILED");

        assertEquals(LabOrderStatus.PAID, result.status());
        verify(repository, never()).save(any());
    }
}
