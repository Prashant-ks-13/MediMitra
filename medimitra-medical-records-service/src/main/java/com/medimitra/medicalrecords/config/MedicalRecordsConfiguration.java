package com.medimitra.medicalrecords.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.medicalrecords.application.EncounterService;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** {@code EncounterRepository} itself is not wired here — its JPA adapter is {@code @Repository}-annotated and self-registering (see its Javadoc). */
@Configuration
public class MedicalRecordsConfiguration {

    @Bean
    public EncounterService encounterService(
            EncounterRepository repository, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new EncounterService(repository, eventPublisher, clockProvider, idGenerator);
    }
}
