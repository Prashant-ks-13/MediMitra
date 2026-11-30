package com.medimitra.patientprofile.domain;

import com.medimitra.common.contracts.event.Relationship;
import java.util.Objects;

public record EmergencyContact(String name, Relationship relationship, String phone) {

    public EmergencyContact {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(relationship, "relationship");
        Objects.requireNonNull(phone, "phone");
    }
}
