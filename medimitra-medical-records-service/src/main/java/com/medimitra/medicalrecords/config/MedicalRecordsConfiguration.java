package com.medimitra.medicalrecords.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.medicalrecords.application.EncounterService;
import com.medimitra.medicalrecords.application.ObservationService;
import com.medimitra.medicalrecords.application.TimelineQueryService;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import com.medimitra.medicalrecords.application.port.ObservationRepository;
import com.medimitra.medicalrecords.application.port.RecordVersionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** {@code EncounterRepository}/{@code ObservationRepository}/{@code RecordVersionRepository} themselves are not wired here — their JPA adapters are {@code @Repository}-annotated and self-registering (see their Javadoc). */
@Configuration
public class MedicalRecordsConfiguration {

    @Bean
    public EncounterService encounterService(
            EncounterRepository repository, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new EncounterService(repository, eventPublisher, clockProvider, idGenerator);
    }

    @Bean
    public ObservationService observationService(
            ObservationRepository repository,
            RecordVersionRepository versionRepository,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            ObjectMapper objectMapper) {
        return new ObservationService(repository, versionRepository, eventPublisher, clockProvider, idGenerator, objectMapper);
    }

    @Bean
    public TimelineQueryService timelineQueryService(EncounterRepository encounterRepository, ObservationRepository observationRepository) {
        return new TimelineQueryService(encounterRepository, observationRepository);
    }
}
