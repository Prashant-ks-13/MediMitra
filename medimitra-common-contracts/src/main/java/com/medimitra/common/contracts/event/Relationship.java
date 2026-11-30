package com.medimitra.common.contracts.event;

/** A caregiver's relationship to the patient they're linked to; carried on {@link FamilyLinkAcceptedV1}. */
public enum Relationship {
    SPOUSE,
    CHILD,
    PARENT,
    SIBLING,
    GUARDIAN,
    OTHER
}
