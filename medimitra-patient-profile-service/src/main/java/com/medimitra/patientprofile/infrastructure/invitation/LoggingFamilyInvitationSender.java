package com.medimitra.patientprofile.infrastructure.invitation;

import com.medimitra.patientprofile.application.port.FamilyInvitationSender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Development-only default: logs the invitation token instead of sending it anywhere. A real
 * deployment MUST replace this with a bean that actually delivers it (e.g. via the Notification
 * service) — never ship this to production, since it writes a live invitation credential to the logs.
 */
public final class LoggingFamilyInvitationSender implements FamilyInvitationSender {

    private static final Logger log = LoggerFactory.getLogger(LoggingFamilyInvitationSender.class);

    @Override
    public void send(String contactEmail, String invitationToken) {
        log.warn("DEV ONLY — no real invitation channel configured; token for {} is {}", contactEmail, invitationToken);
    }
}
