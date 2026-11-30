package com.medimitra.common.contracts.event;

import com.medimitra.common.core.UserId;
import java.time.Instant;
import java.util.UUID;

/** Published by Patient Profile on {@code family-link.accepted}; Consent &amp; Access consumes this to create the real consent grant once it exists. */
public record FamilyLinkAcceptedV1(UUID patientId, UserId caregiverUserId, Relationship relationship, Instant acceptedAt) {
}
