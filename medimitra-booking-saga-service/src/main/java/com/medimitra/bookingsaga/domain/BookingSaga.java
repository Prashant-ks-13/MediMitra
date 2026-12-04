package com.medimitra.bookingsaga.domain;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Persisted saga state (README section 6 row 16: "PostgreSQL — saga state only, no health or
 * payment data") — {@code amount}/{@code currency} are the orchestrator's own snapshot at payment
 * creation, not a source of truth for anything Payment or Scheduling themselves own. On the happy
 * path this row is never actually read back ({@code PaymentSucceededV1}'s own payload already
 * carries {@code paymentId}/{@code bookingReferenceId}, so {@code onPaymentSucceeded} can act
 * without it) — its purpose is crash recovery and observability: letting {@code SagaRecoveryJob}
 * find sagas stuck mid-flight and resume them, per README section 10.6's "Orchestrator crashes
 * mid-saga" row. {@code region} is captured once at creation from the triggering event's envelope,
 * same pattern as {@code Appointment}/{@code Encounter} — needed because that job has no inbound
 * request or event of its own to read a region from. Pure domain object — no Spring, JPA or Kafka
 * imports, enforced by {@code LayeredArchitectureTest}.
 */
public record BookingSaga(
        UUID id,
        UUID appointmentId,
        UUID paymentId,
        Money amount,
        Region region,
        SagaStatus status,
        String failureReason,
        Instant createdAt,
        Instant updatedAt) {

    public BookingSaga {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(appointmentId, "appointmentId");
        Objects.requireNonNull(paymentId, "paymentId");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    public static BookingSaga create(UUID id, UUID appointmentId, UUID paymentId, Money amount, Region region, Instant now) {
        return new BookingSaga(id, appointmentId, paymentId, amount, region, SagaStatus.PAYMENT_CREATED, null, now, now);
    }

    public BookingSaga confirm(Instant now) {
        return new BookingSaga(id, appointmentId, paymentId, amount, region, SagaStatus.CONFIRMED, null, createdAt, now);
    }

    public BookingSaga fail(String reason, Instant now) {
        return new BookingSaga(id, appointmentId, paymentId, amount, region, SagaStatus.FAILED, reason, createdAt, now);
    }

    public boolean isPaymentCreated() {
        return status == SagaStatus.PAYMENT_CREATED;
    }
}
