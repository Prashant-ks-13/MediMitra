package com.medimitra.providerdirectory.application.port;

/** {@code city} is optional (null = no filter). */
public record LabSearchQuery(String city, int page, int size) {
}
