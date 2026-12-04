package com.medimitra.providerdirectory.application.port;

/**
 * {@code specialty}/{@code city} are optional filters (null = no filter). {@code date} isn't
 * modeled here at all — README section 7's {@code GET /doctors?...&date=} implies live slot
 * availability, which is Scheduling's data, not Provider Directory's; cross-service real-time
 * availability search is out of scope (deferred, not silently dropped — the controller still
 * accepts the query param so the documented API shape doesn't change later).
 */
public record DoctorSearchQuery(String specialty, String city, int page, int size) {
}
