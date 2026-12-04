package com.medimitra.providerdirectory.infrastructure.messaging;

import com.medimitra.common.contracts.event.UserRegisteredV1;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelope;
import com.medimitra.common.messaging.idempotency.AbstractIdempotentConsumer;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.providerdirectory.application.DoctorOnboardingService;

/** Dedupe-protected handler for {@code user.registered}, wired to the actual topic by {@link UserRegisteredKafkaListener}. */
public class UserRegisteredConsumer extends AbstractIdempotentConsumer<UserRegisteredV1> {

    private final DoctorOnboardingService doctorOnboardingService;

    public UserRegisteredConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, DoctorOnboardingService doctorOnboardingService) {
        super(processedEventRepository, clockProvider);
        this.doctorOnboardingService = doctorOnboardingService;
    }

    @Override
    protected void handle(EventEnvelope<UserRegisteredV1> event) {
        doctorOnboardingService.createFromRegistration(event.payload());
    }

    @Override
    protected String consumerName() {
        return "provider-directory-user-registered";
    }
}
