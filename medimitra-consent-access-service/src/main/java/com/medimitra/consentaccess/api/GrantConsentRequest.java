package com.medimitra.consentaccess.api;

import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record GrantConsentRequest(
        @NotNull UUID patientId,
        @NotNull UUID granteeId,
        @NotNull GranteeType granteeType,
        @NotEmpty Set<DataScope> scopes,
        @NotEmpty Set<ConsentAction> actions,
        @NotBlank String purpose,
        Instant validUntil) {
}
