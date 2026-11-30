package com.medimitra.patientprofile.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.medimitra.common.contracts.event.Relationship;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SafetyInfoTest {

    @Test
    void emptyHasNoAllergiesOrContactsAndNoUpdatedAt() {
        UUID patientId = UUID.randomUUID();

        SafetyInfo info = SafetyInfo.empty(patientId);

        assertEquals(patientId, info.patientId());
        assertTrue(info.allergies().isEmpty());
        assertTrue(info.emergencyContacts().isEmpty());
        assertNull(info.updatedAt());
    }

    @Test
    void withDetailsReplacesListsAndSetsUpdatedAt() {
        UUID patientId = UUID.randomUUID();
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        List<Allergy> allergies = List.of(new Allergy("Penicillin", AllergySeverity.SEVERE, "Rash"));
        List<EmergencyContact> contacts = List.of(new EmergencyContact("Asha Rao", Relationship.SPOUSE, "+91-9000000000"));

        SafetyInfo updated = SafetyInfo.empty(patientId).withDetails(allergies, contacts, now);

        assertEquals(allergies, updated.allergies());
        assertEquals(contacts, updated.emergencyContacts());
        assertEquals(now, updated.updatedAt());
    }

    @Test
    void nullListsAreTreatedAsEmpty() {
        SafetyInfo info = new SafetyInfo(UUID.randomUUID(), null, null, null);

        assertTrue(info.allergies().isEmpty());
        assertTrue(info.emergencyContacts().isEmpty());
    }
}
