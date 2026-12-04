package com.medimitra.providerdirectory.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaLabRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "lab")
class LabJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String city;

    private String address;

    private String accreditation;

    @Column(nullable = false)
    private boolean homeCollection;

    /** Base64-encoded X.509 {@code SubjectPublicKeyInfo} DER — long enough for an RSA-2048 key, not just EC. */
    @Column(length = 4000)
    private String resultSigningKey;

    @Column(nullable = false)
    private Instant createdAt;

    protected LabJpaEntity() {
        // JPA
    }

    LabJpaEntity(
            UUID id, String name, String city, String address, String accreditation, boolean homeCollection, String resultSigningKey,
            Instant createdAt) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.address = address;
        this.accreditation = accreditation;
        this.homeCollection = homeCollection;
        this.resultSigningKey = resultSigningKey;
        this.createdAt = createdAt;
    }

    UUID getId() {
        return id;
    }

    String getName() {
        return name;
    }

    String getCity() {
        return city;
    }

    String getAddress() {
        return address;
    }

    String getAccreditation() {
        return accreditation;
    }

    boolean isHomeCollection() {
        return homeCollection;
    }

    String getResultSigningKey() {
        return resultSigningKey;
    }

    Instant getCreatedAt() {
        return createdAt;
    }
}
