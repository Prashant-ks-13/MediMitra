package com.medimitra.consentaccess.api;

import com.medimitra.consentaccess.domain.Consent;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.ConsentStatus;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record ConsentResponse(
        UUID id,
        UUID patientId,
        UUID granteeId,
        GranteeType granteeType,
        Set<DataScope> scopes,
        Set<ConsentAction> actions,
        String purpose,
        Instant validUntil,
        ConsentStatus status,
        Instant grantedAt,
        Instant updatedAt) {

    public static ConsentResponse from(Consent consent) {
        return new ConsentResponse(
                consent.id(), consent.patientId(), consent.granteeId(), consent.granteeType(), consent.scopes(), consent.actions(),
                consent.purpose(), consent.validUntil(), consent.status(), consent.grantedAt(), consent.updatedAt());
    }
}
