package com.medimitra.providerdirectory.application.port;

import java.util.UUID;

/** A search result row. */
public record LabCard(UUID id, String name, String city, boolean homeCollection) {
}
