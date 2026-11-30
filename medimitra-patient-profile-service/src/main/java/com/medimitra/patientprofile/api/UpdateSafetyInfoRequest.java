package com.medimitra.patientprofile.api;

import jakarta.validation.Valid;
import java.util.List;

public record UpdateSafetyInfoRequest(@Valid List<AllergyDto> allergies, @Valid List<EmergencyContactDto> emergencyContacts) {
}
