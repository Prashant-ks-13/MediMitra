package com.medimitra.laborder.domain;

/**
 * README section 12.3's full lifecycle. This branch only ever reaches {@code BOOKED},
 * {@code PAID} or {@code CANCELLED} — collection/sample tracking and result publishing are later
 * branches, same staged-reachability pattern Payment's {@code PaymentStatus} used.
 */
public enum LabOrderStatus {
    BOOKED,
    PAID,
    COLLECTION_SCHEDULED,
    SAMPLE_COLLECTED,
    RECOLLECTION_NEEDED,
    PROCESSING,
    RESULTS_PUBLISHED,
    AMENDED,
    CANCELLED
}
