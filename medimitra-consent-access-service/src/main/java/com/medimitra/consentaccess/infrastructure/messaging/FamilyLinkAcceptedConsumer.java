package com.medimitra.consentaccess.infrastructure.messaging;

import com.medimitra.common.contracts.event.FamilyLinkAcceptedV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.consentaccess.application.ConsentService;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.util.Set;

/**
 * Dedupe-protected handler for {@code family-link.accepted}, wired to the actual topic by
 * {@link FamilyLinkAcceptedKafkaListener}. Closes the loop Patient Profile's {@code FamilyLinkService}
 * opened: the patient already explicitly invited this specific caregiver by email and relationship,
 * and the caregiver already explicitly accepted — this is the second half of one mutual decision,
 * not a fresh consent request, so it auto-activates immediately with a default read-only scope.
 */
public class FamilyLinkAcceptedConsumer extends AbstractIdempotentConsumer<FamilyLinkAcceptedV1> {

    private final ConsentService consentService;

    public FamilyLinkAcceptedConsumer(ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, ConsentService consentService) {
        super(processedEventRepository, clockProvider);
        this.consentService = consentService;
    }

    @Override
    protected void handle(EventEnvelope<FamilyLinkAcceptedV1> event) {
        FamilyLinkAcceptedV1 payload = event.payload();
        consentService.autoGrant(
                payload.patientId(), event.region(), payload.caregiverUserId().value(), GranteeType.CAREGIVER, Set.of(DataScope.RECORDS),
                Set.of(ConsentAction.READ), "family caregiving", null);
    }

    @Override
    protected String consumerName() {
        return "consent-access-family-link-accepted";
    }
}
