package com.medimitra.providerdirectory.api;

import com.medimitra.providerdirectory.application.port.LabCard;
import java.util.UUID;

public record LabCardResponse(UUID id, String name, String city, boolean homeCollection) {

    public static LabCardResponse from(LabCard card) {
        return new LabCardResponse(card.id(), card.name(), card.city(), card.homeCollection());
    }
}
