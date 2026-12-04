package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.domain.Lab;
import java.time.Instant;
import java.util.UUID;

public record LabResponse(
        UUID id, String name, String city, String address, String accreditation, boolean homeCollection, String resultSigningKey,
        Instant createdAt) {

    public static LabResponse from(Lab lab) {
        return new LabResponse(
                lab.id(), lab.name(), lab.city(), lab.address(), lab.accreditation(), lab.homeCollection(), lab.resultSigningKey(),
                lab.createdAt());
    }
}
