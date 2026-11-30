package com.medimitra.consentaccess.infrastructure.messaging;

import com.medimitra.common.contracts.event.AppointmentCheckedInV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.consentaccess.application.ConsentService;
import com.medimitra.consentaccess.domain.ConsentAction;
import com.medimitra.consentaccess.domain.DataScope;
import com.medimitra.consentaccess.domain.GranteeType;
import java.time.Duration;
import java.util.Set;

/**
 * Dedupe-protected handler for {@code appointment.checked_in}, wired to the actual topic by
 * {@link AppointmentCheckedInKafkaListener}. Grants the checked-in doctor time-boxed access for
 * the visit window (README section 9.7) — {@code validUntil} is the check-in time plus a
 * configurable window, not indefinite, unlike the family-link auto-grant.
 */
public class AppointmentCheckedInConsumer extends AbstractIdempotentConsumer<AppointmentCheckedInV1> {

    private final ConsentService consentService;
    private final Duration visitWindow;

    public AppointmentCheckedInConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, ConsentService consentService,
            Duration visitWindow) {
        super(processedEventRepository, clockProvider);
        this.consentService = consentService;
        this.visitWindow = visitWindow;
    }

    @Override
    protected void handle(EventEnvelope<AppointmentCheckedInV1> event) {
        AppointmentCheckedInV1 payload = event.payload();
        consentService.autoGrant(
                payload.patientId(), event.region(), payload.doctorId(), GranteeType.DOCTOR,
                Set.of(DataScope.RECORDS, DataScope.OBSERVATIONS, DataScope.PRESCRIPTIONS), Set.of(ConsentAction.READ, ConsentAction.WRITE),
                "visit access", payload.checkedInAt().plus(visitWindow));
    }

    @Override
    protected String consumerName() {
        return "consent-access-appointment-checked-in";
    }
}
