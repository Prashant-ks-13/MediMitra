package com.medimitra.providerdirectory.infrastructure.persistence;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Package-private: nothing outside this package should ever touch a JPA entity directly —
 * {@link JpaLabTestItemRepository} is the one adapter that maps to/from the domain. One table
 * backs both {@code LabTest} and {@code LabPanel} via the {@code type} discriminator —
 * {@code amountMinor}/{@code currency} mean "price" for a {@code TEST} row and "discount" for a
 * {@code PANEL} row; {@code testCodes} is only ever populated for a {@code PANEL} row. {@code id}
 * is a synthetic surrogate key — the domain's real natural key is ({@code labId}, {@code code}).
 */
@Entity
@Table(name = "lab_test_item", uniqueConstraints = @UniqueConstraint(columnNames = {"lab_id", "code"}))
class LabTestItemJpaEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private UUID labId;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private long amountMinor;

    @Column(nullable = false)
    private String currency;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "lab_panel_test_code", joinColumns = @JoinColumn(name = "lab_test_item_id"))
    @Column(name = "test_code")
    private List<String> testCodes = new ArrayList<>();

    protected LabTestItemJpaEntity() {
        // JPA
    }

    LabTestItemJpaEntity(UUID id, UUID labId, String code, String name, String type, long amountMinor, String currency, List<String> testCodes) {
        this.id = id;
        this.labId = labId;
        this.code = code;
        this.name = name;
        this.type = type;
        this.amountMinor = amountMinor;
        this.currency = currency;
        this.testCodes = new ArrayList<>(testCodes);
    }

    UUID getId() {
        return id;
    }

    UUID getLabId() {
        return labId;
    }

    String getCode() {
        return code;
    }

    String getName() {
        return name;
    }

    String getType() {
        return type;
    }

    long getAmountMinor() {
        return amountMinor;
    }

    String getCurrency() {
        return currency;
    }

    List<String> getTestCodes() {
        return testCodes;
    }
}
