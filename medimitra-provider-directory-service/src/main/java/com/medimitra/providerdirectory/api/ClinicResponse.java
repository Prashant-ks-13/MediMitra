package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.domain.Clinic;
import java.time.Instant;
import java.util.UUID;

public record ClinicResponse(UUID id, String name, String city, String address, Instant createdAt) {

    public static ClinicResponse from(Clinic clinic) {
        return new ClinicResponse(clinic.id(), clinic.name(), clinic.city(), clinic.address(), clinic.createdAt());
    }
}
