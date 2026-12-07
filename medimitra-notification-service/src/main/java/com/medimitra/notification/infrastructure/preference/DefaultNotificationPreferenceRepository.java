package com.medimitra.notification.infrastructure.preference;

import com.medimitra.notification.application.port.NotificationPreferenceRepository;
import com.medimitra.notification.domain.ChannelType;
import java.util.UUID;

/** No preference-setting flow exists yet anywhere in this codebase — every user gets {@link ChannelType#EMAIL}, the only channel with a real, always-resolvable address. */
public class DefaultNotificationPreferenceRepository implements NotificationPreferenceRepository {

    @Override
    public ChannelType findPreference(UUID userId) {
        return ChannelType.EMAIL;
    }
}
