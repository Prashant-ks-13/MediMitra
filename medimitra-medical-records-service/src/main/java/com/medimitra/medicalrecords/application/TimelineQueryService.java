package com.medimitra.medicalrecords.application;

import com.medimitra.common.security.RequiresConsent;
import com.medimitra.medicalrecords.application.port.EncounterRepository;
import com.medimitra.medicalrecords.application.port.ObservationRepository;
import com.medimitra.medicalrecords.domain.Encounter;
import com.medimitra.medicalrecords.domain.Observation;
import com.medimitra.medicalrecords.domain.TimelineEntry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Backs {@code GET /records/{patientId}/timeline} and {@code GET /records/{patientId}/observations}.
 * The LLD's separate async-built read model is deliberately simplified away here: this just
 * queries the normalized {@code Encounter}/{@code Observation} tables directly and merges/sorts
 * in memory — fine at this scale, and a real materialized read model is a well-scoped future
 * optimization if query volume ever demands it, not something to build speculatively now.
 */
public class TimelineQueryService {

    private final EncounterRepository encounterRepository;
    private final ObservationRepository observationRepository;

    public TimelineQueryService(EncounterRepository encounterRepository, ObservationRepository observationRepository) {
        this.encounterRepository = encounterRepository;
        this.observationRepository = observationRepository;
    }

    @RequiresConsent(action = "READ", patientIdParam = "patientId")
    public List<TimelineEntry> timeline(UUID patientId, Instant from, Instant to) {
        List<TimelineEntry> entries = new ArrayList<>();
        for (Encounter encounter : encounterRepository.findByPatientId(patientId)) {
            if (within(encounter.visitAt(), from, to)) {
                entries.add(new TimelineEntry.EncounterEntry(encounter));
            }
        }
        for (Observation observation : observationRepository.findByPatientId(patientId)) {
            if (within(observation.observedAt(), from, to)) {
                entries.add(new TimelineEntry.ObservationEntry(observation));
            }
        }
        entries.sort(Comparator.comparing(TimelineEntry::occurredAt));
        return entries;
    }

    @RequiresConsent(action = "READ", patientIdParam = "patientId")
    public List<Observation> observations(UUID patientId, String testCode) {
        if (testCode == null || testCode.isBlank()) {
            return observationRepository.findByPatientId(patientId);
        }
        return observationRepository.findByPatientIdAndTestCode(patientId, testCode);
    }

    private static boolean within(Instant at, Instant from, Instant to) {
        if (from != null && at.isBefore(from)) {
            return false;
        }
        return to == null || !at.isAfter(to);
    }
}
