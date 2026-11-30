package com.medimitra.patientprofile.api;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.domain.EmergencyContact;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record EmergencyContactDto(@NotBlank String name, @NotNull Relationship relationship, @NotBlank String phone) {

    public static EmergencyContactDto from(EmergencyContact contact) {
        return new EmergencyContactDto(contact.name(), contact.relationship(), contact.phone());
    }

    public EmergencyContact toDomain() {
        return new EmergencyContact(name, relationship, phone);
    }
}
