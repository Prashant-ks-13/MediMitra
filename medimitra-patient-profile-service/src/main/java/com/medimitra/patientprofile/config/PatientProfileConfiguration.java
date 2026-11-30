package com.medimitra.patientprofile.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.common.security.UserDirectoryClient;
import com.medimitra.patientprofile.application.FamilyLinkService;
import com.medimitra.patientprofile.application.PatientCreationService;
import com.medimitra.patientprofile.application.PatientOwnerLookupService;
import com.medimitra.patientprofile.application.PatientProfileService;
import com.medimitra.patientprofile.application.SafetyInfoService;
import com.medimitra.patientprofile.application.port.ConsentPort;
import com.medimitra.patientprofile.application.port.FamilyInvitationSender;
import com.medimitra.patientprofile.application.port.FamilyLinkRepository;
import com.medimitra.patientprofile.application.port.PatientRepository;
import com.medimitra.patientprofile.application.port.SafetyInfoRepository;
import com.medimitra.patientprofile.infrastructure.consent.NoOpConsentPort;
import com.medimitra.patientprofile.infrastructure.invitation.LoggingFamilyInvitationSender;
import com.medimitra.patientprofile.infrastructure.messaging.UserRegisteredConsumer;
import com.medimitra.patientprofile.infrastructure.messaging.UserRegisteredKafkaListener;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@code PatientRepository}/{@code FamilyLinkRepository} themselves are not wired here — their JPA
 * adapters are {@code @Repository}-annotated and self-registering (see their Javadoc).
 */
@Configuration
@EnableConfigurationProperties(PatientProfileFamilyLinkProperties.class)
public class PatientProfileConfiguration {

    @Bean
    public PatientCreationService patientCreationService(
            PatientRepository repository, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new PatientCreationService(repository, eventPublisher, clockProvider, idGenerator);
    }

    @Bean
    public PatientProfileService patientProfileService(
            PatientRepository repository, EventPublisher eventPublisher, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new PatientProfileService(repository, eventPublisher, clockProvider, idGenerator);
    }

    @Bean
    public UserRegisteredConsumer userRegisteredConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, PatientCreationService patientCreationService) {
        return new UserRegisteredConsumer(processedEventRepository, clockProvider, patientCreationService);
    }

    @Bean
    public UserRegisteredKafkaListener userRegisteredKafkaListener(EventEnvelopeCodec codec, UserRegisteredConsumer consumer) {
        return new UserRegisteredKafkaListener(codec, consumer);
    }

    @Bean
    @ConditionalOnMissingBean
    public FamilyInvitationSender familyInvitationSender() {
        return new LoggingFamilyInvitationSender();
    }

    @Bean
    @ConditionalOnMissingBean
    public ConsentPort consentPort() {
        return new NoOpConsentPort();
    }

    @Bean
    public FamilyLinkService familyLinkService(
            FamilyLinkRepository repository,
            PatientRepository patientRepository,
            UserDirectoryClient userDirectoryClient,
            FamilyInvitationSender invitationSender,
            ConsentPort consentPort,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            PatientProfileFamilyLinkProperties familyLinkProperties) {
        return new FamilyLinkService(
                repository, patientRepository, userDirectoryClient, invitationSender, consentPort, eventPublisher, clockProvider,
                idGenerator, Duration.ofSeconds(familyLinkProperties.getInvitationTtlSeconds()));
    }

    @Bean
    public SafetyInfoService safetyInfoService(
            SafetyInfoRepository repository, PatientRepository patientRepository, ClockProvider clockProvider) {
        return new SafetyInfoService(repository, patientRepository, clockProvider);
    }

    @Bean
    public PatientOwnerLookupService patientOwnerLookupService(PatientRepository repository) {
        return new PatientOwnerLookupService(repository);
    }
}
