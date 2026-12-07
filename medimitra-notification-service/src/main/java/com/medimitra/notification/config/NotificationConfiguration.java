package com.medimitra.notification.config;

import com.medimitra.common.core.ClockProvider;
import com.medimitra.common.messaging.EventEnvelopeCodec;
import com.medimitra.common.messaging.idempotency.ProcessedEventRepository;
import com.medimitra.common.security.PatientOwnershipClient;
import com.medimitra.common.security.ServiceTokenProvider;
import com.medimitra.notification.application.NotificationChannelFactory;
import com.medimitra.notification.application.NotificationService;
import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.application.port.NotificationPreferenceRepository;
import com.medimitra.notification.application.port.TemplateRenderer;
import com.medimitra.notification.application.port.UserContactClient;
import com.medimitra.notification.infrastructure.channel.LoggingEmailChannel;
import com.medimitra.notification.infrastructure.channel.LoggingPushChannel;
import com.medimitra.notification.infrastructure.channel.LoggingSmsChannel;
import com.medimitra.notification.infrastructure.channel.LoggingWhatsAppChannel;
import com.medimitra.notification.infrastructure.client.RestUserContactClient;
import com.medimitra.notification.infrastructure.messaging.AppointmentBookedConsumer;
import com.medimitra.notification.infrastructure.messaging.AppointmentBookedKafkaListener;
import com.medimitra.notification.infrastructure.messaging.LabOrderBookedConsumer;
import com.medimitra.notification.infrastructure.messaging.LabOrderBookedKafkaListener;
import com.medimitra.notification.infrastructure.preference.DefaultNotificationPreferenceRepository;
import com.medimitra.notification.infrastructure.template.SimpleTemplateRenderer;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties(NotificationProperties.class)
public class NotificationConfiguration {

    @Bean
    public UserContactClient userContactClient(
            RestClient.Builder restClientBuilder, ServiceTokenProvider serviceTokenProvider, NotificationProperties properties) {
        NotificationProperties.IdentityAccess config = properties.getIdentityAccess();
        return new RestUserContactClient(restClientBuilder, config.getBaseUrl(), serviceTokenProvider, config.getAudience());
    }

    @Bean
    public NotificationPreferenceRepository notificationPreferenceRepository() {
        return new DefaultNotificationPreferenceRepository();
    }

    @Bean
    public TemplateRenderer templateRenderer() {
        return new SimpleTemplateRenderer();
    }

    @Bean
    public LoggingSmsChannel smsChannel() {
        return new LoggingSmsChannel();
    }

    @Bean
    public LoggingEmailChannel emailChannel() {
        return new LoggingEmailChannel();
    }

    @Bean
    public LoggingWhatsAppChannel whatsAppChannel() {
        return new LoggingWhatsAppChannel();
    }

    @Bean
    public LoggingPushChannel pushChannel() {
        return new LoggingPushChannel();
    }

    @Bean
    public NotificationChannelFactory notificationChannelFactory(
            LoggingSmsChannel smsChannel, LoggingEmailChannel emailChannel, LoggingWhatsAppChannel whatsAppChannel,
            LoggingPushChannel pushChannel) {
        return new NotificationChannelFactory(List.<Channel>of(smsChannel, emailChannel, whatsAppChannel, pushChannel));
    }

    @Bean
    public NotificationService notificationService(
            UserContactClient userContactClient,
            NotificationPreferenceRepository preferenceRepository,
            NotificationChannelFactory channelFactory,
            TemplateRenderer templateRenderer) {
        return new NotificationService(userContactClient, preferenceRepository, channelFactory, templateRenderer);
    }

    @Bean
    public AppointmentBookedConsumer appointmentBookedConsumer(
            ProcessedEventRepository processedEventRepository, ClockProvider clockProvider, NotificationService notificationService) {
        return new AppointmentBookedConsumer(processedEventRepository, clockProvider, notificationService);
    }

    @Bean
    public AppointmentBookedKafkaListener appointmentBookedKafkaListener(EventEnvelopeCodec codec, AppointmentBookedConsumer consumer) {
        return new AppointmentBookedKafkaListener(codec, consumer);
    }

    @Bean
    public LabOrderBookedConsumer labOrderBookedConsumer(
            ProcessedEventRepository processedEventRepository,
            ClockProvider clockProvider,
            NotificationService notificationService,
            PatientOwnershipClient patientOwnershipClient) {
        return new LabOrderBookedConsumer(processedEventRepository, clockProvider, notificationService, patientOwnershipClient);
    }

    @Bean
    public LabOrderBookedKafkaListener labOrderBookedKafkaListener(EventEnvelopeCodec codec, LabOrderBookedConsumer consumer) {
        return new LabOrderBookedKafkaListener(codec, consumer);
    }
}
