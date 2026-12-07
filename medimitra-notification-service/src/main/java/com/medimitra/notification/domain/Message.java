package com.medimitra.notification.domain;

import com.medimitra.common.core.Region;
import java.util.Map;
import java.util.UUID;

/**
 * README section 11.12's {@code Message} abstraction — deliberately without the diagram's own
 * {@code #channel}/{@code deliver(Recipient)}: a {@code Message} knowing its own delivery channel
 * would make it depend on {@code Channel}, an outbound port, which domain objects may never do
 * here (same hexagonal rule every other service in this codebase follows). {@code NotificationService}
 * (application layer) owns picking the channel and actually delivering instead — functionally the
 * same Bridge pattern (message types × channel implementations stay decoupled), just assembled one
 * layer up. {@code recipientUserId} is always a real Identity &amp; Access user id by the time a
 * {@code Message} is constructed — any {@code patientId}-shaped id from an event payload is
 * resolved to its owning user id (via {@code common-security}'s {@code PatientOwnershipClient})
 * before that happens, never passed through as-is.
 */
public sealed interface Message permits AppointmentReminderMessage, LabOrderBookedMessage {

    UUID recipientUserId();

    Region region();

    String templateKey();

    Map<String, Object> model();
}
