package com.medimitra.patientprofile.application.port;

/** Delivers a family-link invitation token to the invited caregiver's contact email. */
public interface FamilyInvitationSender {
    void send(String contactEmail, String invitationToken);
}
