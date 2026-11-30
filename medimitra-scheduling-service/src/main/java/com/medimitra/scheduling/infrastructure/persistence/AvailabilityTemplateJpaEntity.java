package com.medimitra.scheduling.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Package-private: nothing outside this package should ever touch a JPA entity directly —
 * {@link JpaAvailabilityTemplateRepository} is the one adapter that maps to/from the domain.
 * {@code doctorId} is the primary key itself — one template per doctor, resubmitting replaces it.
 */
@Entity
@Table(name = "availability_template")
class AvailabilityTemplateJpaEntity {

    @Id
    private UUID doctorId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "availability_template_window", joinColumns = @JoinColumn(name = "doctor_id"))
    private List<WeeklyWindowEmbeddable> windows = new ArrayList<>();

    @Column(nullable = false)
    private int slotMinutes;

    @Column(nullable = false)
    private String zone;

    protected AvailabilityTemplateJpaEntity() {
        // JPA
    }

    AvailabilityTemplateJpaEntity(UUID doctorId, List<WeeklyWindowEmbeddable> windows, int slotMinutes, String zone) {
        this.doctorId = doctorId;
        this.windows = new ArrayList<>(windows);
        this.slotMinutes = slotMinutes;
        this.zone = zone;
    }

    UUID getDoctorId() {
        return doctorId;
    }

    List<WeeklyWindowEmbeddable> getWindows() {
        return windows;
    }

    int getSlotMinutes() {
        return slotMinutes;
    }

    String getZone() {
        return zone;
    }
}
