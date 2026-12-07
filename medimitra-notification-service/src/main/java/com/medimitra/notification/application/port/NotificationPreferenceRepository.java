package com.medimitra.notification.application.port;

import com.medimitra.notification.domain.ChannelType;
import java.util.UUID;

/**
 * README section 11.12's {@code PreferenceRepository}. No endpoint anywhere in the README lets a
 * user actually set a preference (row 12's "user preferences" feature has no documented API or
 * entity beyond this one class in the LLD) — the default adapter always returns one fixed channel,
 * same deferred-but-real-port shape as {@code PassThroughConsentPolicy}/{@code SearchIndexPort}.
 */
public interface NotificationPreferenceRepository {

    ChannelType findPreference(UUID userId);
}
