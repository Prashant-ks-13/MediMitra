package com.medimitra.medicalrecords.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaEncounterRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "encounter")
class EncounterJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID patientId;

    @Column(nullable = false)
    private UUID doctorId;

    private UUID appointmentId;

    @Column(nullable = false)
    private String region;

    @Column(nullable = false)
    private Instant visitAt;

    @Column(columnDefinition = "TEXT")
    private String chiefComplaint;

    @Column(columnDefinition = "TEXT")
    private String doctorNotes;

    @Column(nullable = false)
    private String source;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "encounter_prescription_item", joinColumns = @JoinColumn(name = "encounter_id"))
    private List<PrescriptionItemEmbeddable> prescriptionItems = new ArrayList<>();

    @Column(nullable = false)
    private Instant createdAt;

    protected EncounterJpaEntity() {
        // JPA
    }

    EncounterJpaEntity(
            UUID id,
            UUID patientId,
            UUID doctorId,
            UUID appointmentId,
            String region,
            Instant visitAt,
            String chiefComplaint,
            String doctorNotes,
            String source,
            List<PrescriptionItemEmbeddable> prescriptionItems,
            Instant createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.appointmentId = appointmentId;
        this.region = region;
        this.visitAt = visitAt;
        this.chiefComplaint = chiefComplaint;
        this.doctorNotes = doctorNotes;
        this.source = source;
        this.prescriptionItems = new ArrayList<>(prescriptionItems);
        this.createdAt = createdAt;
    }

    UUID getId() {
        return id;
    }

    UUID getPatientId() {
        return patientId;
    }

    UUID getDoctorId() {
        return doctorId;
    }

    UUID getAppointmentId() {
        return appointmentId;
    }

    String getRegion() {
        return region;
    }

    Instant getVisitAt() {
        return visitAt;
    }

    String getChiefComplaint() {
        return chiefComplaint;
    }

    String getDoctorNotes() {
        return doctorNotes;
    }

    String getSource() {
        return source;
    }

    List<PrescriptionItemEmbeddable> getPrescriptionItems() {
        return prescriptionItems;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
