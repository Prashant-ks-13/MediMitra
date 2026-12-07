package com.medimitra.notification.application;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.application.port.NotificationPreferenceRepository;
import com.medimitra.notification.application.port.TemplateRenderer;
import com.medimitra.notification.application.port.UserContactClient;
import com.medimitra.notification.domain.ChannelType;
import com.medimitra.notification.domain.DeliveryResult;
import com.medimitra.notification.domain.Message;
import com.medimitra.notification.domain.Recipient;
import com.medimitra.notification.domain.RenderedContent;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * README section 11.12's {@code NotificationService}. No-op (logged, not thrown) if the recipient
 * can no longer be resolved — the account may have been deleted between the triggering event firing
 * and this consumer running; a lost notification is an acceptable outcome, failing (and retrying
 * forever, then dead-lettering) the whole Kafka message is not.
 */
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final UserContactClient userContactClient;
    private final NotificationPreferenceRepository preferenceRepository;
    private final NotificationChannelFactory channelFactory;
    private final TemplateRenderer templateRenderer;

    public NotificationService(
            UserContactClient userContactClient,
            NotificationPreferenceRepository preferenceRepository,
            NotificationChannelFactory channelFactory,
            TemplateRenderer templateRenderer) {
        this.userContactClient = userContactClient;
        this.preferenceRepository = preferenceRepository;
        this.channelFactory = channelFactory;
        this.templateRenderer = templateRenderer;
    }

    public void send(Message message) {
        Optional<Recipient> recipient = userContactClient.findRecipient(message.recipientUserId());
        if (recipient.isEmpty()) {
            log.info("skipping notification {}: no account found for user {}", message.templateKey(), message.recipientUserId());
            return;
        }
        ChannelType preference = preferenceRepository.findPreference(message.recipientUserId());
        Channel channel = channelFactory.forPreference(preference);
        RenderedContent content = templateRenderer.render(message.templateKey(), message.model());
        DeliveryResult result = channel.send(recipient.get(), content);
        log.info("notification {} delivered={} via {}", message.templateKey(), result.success(), result.channel());
    }
}
