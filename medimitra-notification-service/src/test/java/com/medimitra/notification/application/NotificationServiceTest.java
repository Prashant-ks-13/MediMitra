package com.medimitra.notification.application;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.medimitra.common.core.Region;
import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.application.port.NotificationPreferenceRepository;
import com.medimitra.notification.application.port.TemplateRenderer;
import com.medimitra.notification.application.port.UserContactClient;
import com.medimitra.notification.domain.AppointmentReminderMessage;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class NotificationServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T09:00:00Z");

    @Test
    void sendResolvesTheRecipientPreferenceAndChannelThenDelivers() {
        UUID userId = UUID.randomUUID();
        Recipient recipient = new Recipient(userId, "patient@example.com", Region.IN);
        UserContactClient userContactClient = mock(UserContactClient.class);
        when(userContactClient.findRecipient(userId)).thenReturn(Optional.of(recipient));
        NotificationPreferenceRepository preferenceRepository = mock(NotificationPreferenceRepository.class);
        when(preferenceRepository.findPreference(userId)).thenReturn(ChannelType.EMAIL);
        Channel emailChannel = mock(Channel.class);
        when(emailChannel.type()).thenReturn(ChannelType.EMAIL);
        when(emailChannel.send(any(), any())).thenReturn(new DeliveryResult(ChannelType.EMAIL, true, "sent"));
        NotificationChannelFactory channelFactory = new NotificationChannelFactory(List.of(emailChannel));
        TemplateRenderer templateRenderer = mock(TemplateRenderer.class);
        RenderedContent content = new RenderedContent("subject", "body");
        when(templateRenderer.render(eq(AppointmentReminderMessage.TEMPLATE_KEY), any())).thenReturn(content);
        NotificationService service = new NotificationService(userContactClient, preferenceRepository, channelFactory, templateRenderer);

        service.send(new AppointmentReminderMessage(userId, Region.IN, UUID.randomUUID(), NOW));

        verify(emailChannel).send(recipient, content);
    }

    @Test
    void sendIsANoOpWhenTheRecipientCannotBeResolved() {
        UUID userId = UUID.randomUUID();
        UserContactClient userContactClient = mock(UserContactClient.class);
        when(userContactClient.findRecipient(userId)).thenReturn(Optional.empty());
        NotificationPreferenceRepository preferenceRepository = mock(NotificationPreferenceRepository.class);
        Channel emailChannel = mock(Channel.class);
        when(emailChannel.type()).thenReturn(ChannelType.EMAIL);
        NotificationChannelFactory channelFactory = new NotificationChannelFactory(List.of(emailChannel));
        TemplateRenderer templateRenderer = mock(TemplateRenderer.class);
        NotificationService service = new NotificationService(userContactClient, preferenceRepository, channelFactory, templateRenderer);

        service.send(new AppointmentReminderMessage(userId, Region.IN, UUID.randomUUID(), NOW));

        verify(emailChannel, never()).send(any(), any());
        verify(preferenceRepository, never()).findPreference(any());
    }
}
