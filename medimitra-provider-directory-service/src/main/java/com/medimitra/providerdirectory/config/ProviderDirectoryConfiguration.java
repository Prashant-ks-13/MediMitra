package com.medimitra.providerdirectory.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.providerdirectory.application.ClinicService;
import com.medimitra.providerdirectory.application.DoctorOnboardingService;
import com.medimitra.providerdirectory.application.DoctorProfileService;
import com.medimitra.providerdirectory.application.DoctorVerificationService;
import com.medimitra.providerdirectory.application.LabService;
import com.medimitra.providerdirectory.application.LabTestItemService;
import com.medimitra.providerdirectory.application.ProviderSearchService;
import com.medimitra.providerdirectory.application.port.ClinicRepository;
import com.medimitra.providerdirectory.application.port.DoctorRepository;
import com.medimitra.providerdirectory.application.port.LabRepository;
import com.medimitra.providerdirectory.application.port.LabTestItemRepository;
import com.medimitra.providerdirectory.application.port.LicenceVerificationPort;
import com.medimitra.providerdirectory.application.port.SearchIndexPort;
import com.medimitra.providerdirectory.infrastructure.licence.StructuralLicenceVerificationPort;
import com.medimitra.providerdirectory.infrastructure.messaging.UserRegisteredConsumer;
import com.medimitra.providerdirectory.infrastructure.messaging.UserRegisteredKafkaListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * {@code DoctorRepository}/{@code ClinicRepository} themselves are not wired here — their JPA
 * adapters are {@code @Repository}-annotated and self-registering (see their Javadoc).
 */
@Configuration
public class ProviderDirectoryConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public LicenceVerificationPort licenceVerificationPort() {
        return new StructuralLicenceVerificationPort();
    }

    @Bean
    public DoctorOnboardingService doctorOnboardingService(DoctorRepository repository, ClockProvider clockProvider) {
        return new DoctorOnboardingService(repository, clockProvider);
    }

    @Bean
    public DoctorProfileService doctorProfileService(DoctorRepository repository, ClockProvider clockProvider) {
        return new DoctorProfileService(repository, clockProvider);
    }

    @Bean
    public DoctorVerificationService doctorVerificationService(
            DoctorRepository repository,
            LicenceVerificationPort licenceVerificationPort,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator) {
        return new DoctorVerificationService(repository, licenceVerificationPort, eventPublisher, clockProvider, idGenerator);
    }

    @Bean
    public ClinicService clinicService(ClinicRepository repository, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new ClinicService(repository, clockProvider, idGenerator);
    }

    @Bean
    public LabService labService(LabRepository repository, ClockProvider clockProvider, IdGenerator idGenerator) {
        return new LabService(repository, clockProvider, idGenerator);
    }

    @Bean
    public LabTestItemService labTestItemService(LabRepository labRepository, LabTestItemRepository repository) {
        return new LabTestItemService(labRepository, repository);
    }

    @Bean
    public ProviderSearchService providerSearchService(SearchIndexPort searchIndexPort) {
        return new ProviderSearchService(searchIndexPort);
    }

    @Bean
    public UserRegisteredConsumer userRegisteredConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, DoctorOnboardingService doctorOnboardingService) {
        return new UserRegisteredConsumer(processedEventRepository, clockProvider, doctorOnboardingService);
    }

    @Bean
    public UserRegisteredKafkaListener userRegisteredKafkaListener(EventEnvelopeCodec codec, UserRegisteredConsumer consumer) {
        return new UserRegisteredKafkaListener(codec, consumer);
    }
}
