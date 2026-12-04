package com.medimitra.providerdirectory.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Package-private: nothing outside this package should ever touch a JPA entity directly — {@link JpaClinicRepository} is the one adapter that maps to/from the domain. */
@Entity
@Table(name = "clinic")
class ClinicJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String city;

    private String address;

    @Column(nullable = false)
    private Instant createdAt;

    protected ClinicJpaEntity() {
        // JPA
    }

    ClinicJpaEntity(UUID id, String name, String city, String address, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.city = city;
        this.address = address;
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

    Instant getCreatedAt() {
        return createdAt;
    }
}
