package com.medimitra.notification.application;

import com.medimitra.notification.application.port.Channel;
import com.medimitra.notification.domain.ChannelType;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * README section 11.12's {@code NotificationChannelFactory} — deliberately without the diagram's
 * {@code Region} parameter: every channel today is a logging stub with no real per-region routing
 * (e.g. a different SMS gateway per cell), so there is nothing yet for a region to select between.
 */
public class NotificationChannelFactory {

    private final Map<ChannelType, Channel> channelsByType;

    public NotificationChannelFactory(List<Channel> channels) {
        this.channelsByType = channels.stream().collect(Collectors.toMap(Channel::type, Function.identity()));
    }

    public Channel forPreference(ChannelType preference) {
        Channel channel = channelsByType.get(preference);
        if (channel == null) {
            throw new IllegalStateException("no Channel registered for " + preference);
        }
        return channel;
    }
}
