package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.application.port.DoctorCard;
import java.util.Set;
import java.util.UUID;

public record DoctorCardResponse(UUID id, Set<String> specialties, Set<String> languages) {

    public static DoctorCardResponse from(DoctorCard card) {
        return new DoctorCardResponse(card.id(), card.specialties(), card.languages());
    }
}
