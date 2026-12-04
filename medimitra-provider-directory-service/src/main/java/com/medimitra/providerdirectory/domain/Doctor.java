package com.medimitra.providerdirectory.domain;

import com.medimitra.common.core.Money;
import com.medimitra.common.core.Region;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * {@code id} IS the doctor's own Identity &amp; Access user id — there is no separate Provider
 * Directory id, same convention Scheduling already uses for its own {@code doctorId} field, so a
 * {@code doctorId} anywhere else in the system is always directly this id, never a lookup away
 * from it. {@code specialties} is a free-form code/name set rather than a fixed enum — the real
 * medical-specialty taxonomy is far larger than anything worth hand-enumerating here.
 * {@code consultationFee} is nullable — a doctor hasn't necessarily set one yet, and the Booking
 * Saga Orchestrator (the one real consumer of this field) falls back to its own placeholder price
 * when it's absent, same as it already does for payment method. Pure domain object — no Spring,
 * JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record Doctor(
        UUID id,
        Region region,
        String licenceNumber,
        Set<String> specialties,
        Set<UUID> clinicIds,
        Set<String> languages,
        Money consultationFee,
        VerificationStatus status,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt) {

    public Doctor {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(specialties, "specialties");
        Objects.requireNonNull(clinicIds, "clinicIds");
        Objects.requireNonNull(languages, "languages");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
    }

    /** A bare record created the moment {@code user.registered} (role {@code DOCTOR}) arrives; the doctor fills in the rest themselves. */
    public static Doctor pending(UUID id, Region region, Instant now) {
        return new Doctor(id, region, null, Set.of(), Set.of(), Set.of(), null, VerificationStatus.PENDING, null, now, now);
    }

    public Doctor withProfile(
            String licenceNumber, Set<String> specialties, Set<UUID> clinicIds, Set<String> languages, Money consultationFee, Instant now) {
        return new Doctor(id, region, licenceNumber, Set.copyOf(specialties), Set.copyOf(clinicIds), Set.copyOf(languages), consultationFee,
                status, rejectionReason, createdAt, now);
    }

    public Doctor verify(Instant now) {
        return new Doctor(
                id, region, licenceNumber, specialties, clinicIds, languages, consultationFee, VerificationStatus.VERIFIED, null, createdAt,
                now);
    }

    public Doctor reject(String reason, Instant now) {
        return new Doctor(
                id, region, licenceNumber, specialties, clinicIds, languages, consultationFee, VerificationStatus.REJECTED, reason, createdAt,
                now);
    }

    public boolean isPending() {
        return status == VerificationStatus.PENDING;
    }

    public boolean isOwnedBy(UUID requestingUserId) {
        return id.equals(requestingUserId);
    }
}
