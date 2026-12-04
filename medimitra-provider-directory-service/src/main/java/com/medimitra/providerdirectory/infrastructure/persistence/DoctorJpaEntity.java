package com.medimitra.providerdirectory.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaDoctorRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "doctor")
class DoctorJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String region;

    private String licenceNumber;

    private Long consultationFeeMinor;

    private String consultationFeeCurrency;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "doctor_specialty", joinColumns = @JoinColumn(name = "doctor_id"))
    @Column(name = "specialty")
    private Set<String> specialties = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "doctor_clinic", joinColumns = @JoinColumn(name = "doctor_id"))
    @Column(name = "clinic_id")
    private Set<UUID> clinicIds = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "doctor_language", joinColumns = @JoinColumn(name = "doctor_id"))
    @Column(name = "language")
    private Set<String> languages = new HashSet<>();

    @Column(nullable = false)
    private String status;

    private String rejectionReason;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    protected DoctorJpaEntity() {
        // JPA
    }

    DoctorJpaEntity(
            UUID id,
            String region,
            String licenceNumber,
            Set<String> specialties,
            Set<UUID> clinicIds,
            Set<String> languages,
            Long consultationFeeMinor,
            String consultationFeeCurrency,
            String status,
            String rejectionReason,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.region = region;
        this.licenceNumber = licenceNumber;
        this.specialties = new HashSet<>(specialties);
        this.clinicIds = new HashSet<>(clinicIds);
        this.languages = new HashSet<>(languages);
        this.consultationFeeMinor = consultationFeeMinor;
        this.consultationFeeCurrency = consultationFeeCurrency;
        this.status = status;
        this.rejectionReason = rejectionReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    UUID getId() {
        return id;
    }

    String getRegion() {
        return region;
    }

    String getLicenceNumber() {
        return licenceNumber;
    }

    Long getConsultationFeeMinor() {
        return consultationFeeMinor;
    }

    String getConsultationFeeCurrency() {
        return consultationFeeCurrency;
    }

    Set<String> getSpecialties() {
        return specialties;
    }

    Set<UUID> getClinicIds() {
        return clinicIds;
    }

    Set<String> getLanguages() {
        return languages;
    }

    String getStatus() {
        return status;
    }

    String getRejectionReason() {
        return rejectionReason;
    }

    Instant getCreatedAt() {
        return createdAt;
    }

    Instant getUpdatedAt() {
        return updatedAt;
    }
}
