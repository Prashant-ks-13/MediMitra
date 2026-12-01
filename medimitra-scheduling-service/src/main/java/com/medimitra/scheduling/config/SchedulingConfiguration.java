package com.medimitra.scheduling.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.core.IdGenerator;
import com.medimitra.common.messaging.EventPublisher;
import com.medimitra.common.security.PaymentVerificationClient;
import com.medimitra.scheduling.application.AvailabilityService;
import com.medimitra.scheduling.application.BookingService;
import com.medimitra.scheduling.application.HoldExpiryJob;
import com.medimitra.scheduling.application.port.AppointmentRepository;
import com.medimitra.scheduling.application.port.AvailabilityTemplateRepository;
import com.medimitra.scheduling.application.port.SlotRepository;
import com.medimitra.scheduling.domain.FixedIntervalStrategy;
import com.medimitra.scheduling.domain.SlotGenerationStrategy;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** {@code AvailabilityTemplateRepository}/{@code SlotRepository}/{@code AppointmentRepository} themselves are not wired here — their JPA adapters are {@code @Repository}-annotated and self-registering (see their Javadoc). */
@Configuration
@EnableConfigurationProperties(SchedulingBookingProperties.class)
public class SchedulingConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SlotGenerationStrategy slotGenerationStrategy() {
        return new FixedIntervalStrategy();
    }

    @Bean
    public AvailabilityService availabilityService(
            AvailabilityTemplateRepository templateRepository,
            SlotRepository slotRepository,
            SlotGenerationStrategy strategy,
            IdGenerator idGenerator) {
        return new AvailabilityService(templateRepository, slotRepository, strategy, idGenerator);
    }

    @Bean
    public BookingService bookingService(
            SlotRepository slotRepository,
            AppointmentRepository appointmentRepository,
            EventPublisher eventPublisher,
            ClockProvider clockProvider,
            IdGenerator idGenerator,
            SchedulingBookingProperties bookingProperties,
            PaymentVerificationClient paymentVerificationClient) {
        return new BookingService(
                slotRepository, appointmentRepository, eventPublisher, clockProvider, idGenerator,
                Duration.ofSeconds(bookingProperties.getHoldTtlSeconds()), paymentVerificationClient);
    }

    @Bean
    public HoldExpiryJob holdExpiryJob(
            SlotRepository slotRepository, AppointmentRepository appointmentRepository, BookingService bookingService,
            ClockProvider clockProvider) {
        return new HoldExpiryJob(slotRepository, appointmentRepository, bookingService, clockProvider);
    }
}
