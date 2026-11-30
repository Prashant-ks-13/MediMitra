package com.medimitra.patientprofile.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from {@code medimitra.patient-profile.family-link.*}. */
@ConfigurationProperties(prefix = "medimitra.patient-profile.family-link")
public class PatientProfileFamilyLinkProperties {

    /** A caregiver invite is a shared link, not a login code — days, not minutes, is the realistic default. */
    private long invitationTtlSeconds = 604_800;

    public long getInvitationTtlSeconds() {
        return invitationTtlSeconds;
    }

    public void setInvitationTtlSeconds(long invitationTtlSeconds) {
        this.invitationTtlSeconds = invitationTtlSeconds;
    }
}
