package com.medimitra.providerdirectory.application.port;

import java.util.Set;
import java.util.UUID;

/** A search result row — only ever {@code VERIFIED} doctors (README section 11.8: this is what patients/AI see, not the onboarding queue). */
public record DoctorCard(UUID id, Set<String> specialties, Set<String> languages) {
}
