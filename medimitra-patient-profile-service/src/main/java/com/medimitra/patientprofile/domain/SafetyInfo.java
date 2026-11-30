package com.medimitra.patientprofile.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * One-to-one with {@link Patient} — {@code patientId} doubles as this aggregate's own id, since
 * every patient has exactly one safety-info section (README section 6: "emergency contacts,
 * allergies list"). {@link #empty(UUID)} is what a patient who has never filled this in sees, not
 * a 404 — unlike {@code Patient} itself, this section has no natural "not created yet" error state.
 * Pure domain object — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record SafetyInfo(UUID patientId, List<Allergy> allergies, List<EmergencyContact> emergencyContacts, Instant updatedAt) {

    public SafetyInfo(UUID patientId, List<Allergy> allergies, List<EmergencyContact> emergencyContacts, Instant updatedAt) {
        Objects.requireNonNull(patientId, "patientId");
        this.patientId = patientId;
        this.allergies = allergies == null ? List.of() : List.copyOf(allergies);
        this.emergencyContacts = emergencyContacts == null ? List.of() : List.copyOf(emergencyContacts);
        this.updatedAt = updatedAt;
    }

    public static SafetyInfo empty(UUID patientId) {
        return new SafetyInfo(patientId, List.of(), List.of(), null);
    }

    public SafetyInfo withDetails(List<Allergy> allergies, List<EmergencyContact> emergencyContacts, Instant now) {
        return new SafetyInfo(patientId, allergies, emergencyContacts, now);
    }
}
