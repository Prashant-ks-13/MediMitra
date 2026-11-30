package com.medimitra.patientprofile.api;

import com.medimitra.common.contracts.event.Relationship;
import com.medimitra.patientprofile.domain.FamilyLink;
import com.medimitra.patientprofile.domain.FamilyLinkStatus;
import java.time.Instant;
import java.util.UUID;

public record FamilyLinkResponse(
        UUID id,
        UUID patientId,
        UUID caregiverUserId,
        String contactEmail,
        Relationship relationship,
        FamilyLinkStatus status,
        Instant invitedAt,
        Instant respondedAt) {

    public static FamilyLinkResponse from(FamilyLink link) {
        return new FamilyLinkResponse(
                link.id(), link.patientId(), link.caregiverUserId(), link.contactEmail(), link.relationship(), link.status(),
                link.invitedAt(), link.respondedAt());
    }
}
