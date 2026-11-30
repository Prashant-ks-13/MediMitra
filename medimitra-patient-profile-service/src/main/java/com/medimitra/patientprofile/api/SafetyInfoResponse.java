package com.medimitra.patientprofile.api;

import com.medimitra.patientprofile.domain.SafetyInfo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SafetyInfoResponse(UUID patientId, List<AllergyDto> allergies, List<EmergencyContactDto> emergencyContacts, Instant updatedAt) {

    public static SafetyInfoResponse from(SafetyInfo safetyInfo) {
        return new SafetyInfoResponse(
                safetyInfo.patientId(), safetyInfo.allergies().stream().map(AllergyDto::from).toList(),
                safetyInfo.emergencyContacts().stream().map(EmergencyContactDto::from).toList(), safetyInfo.updatedAt());
    }
}
