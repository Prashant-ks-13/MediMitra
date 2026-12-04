package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.domain.Doctor;
import com.medimitra.providerdirectory.domain.VerificationStatus;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record DoctorResponse(
        UUID id,
        String licenceNumber,
        Set<String> specialties,
        Set<UUID> clinicIds,
        Set<String> languages,
        Long consultationFeeMinor,
        String consultationFeeCurrency,
        VerificationStatus status,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt) {

    public static DoctorResponse from(Doctor doctor) {
        return new DoctorResponse(
                doctor.id(), doctor.licenceNumber(), doctor.specialties(), doctor.clinicIds(), doctor.languages(),
                doctor.consultationFee() == null ? null : doctor.consultationFee().amountMinor(),
                doctor.consultationFee() == null ? null : doctor.consultationFee().currency(), doctor.status(), doctor.rejectionReason(),
                doctor.createdAt(), doctor.updatedAt());
    }
}
