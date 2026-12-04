package com.medimitra.providerdirectory.domain;

import com.medimitra.common.core.Money;
import java.util.Objects;
import java.util.UUID;

/** A single orderable lab test — the Composite's leaf. */
public record LabTest(UUID labId, String code, String name, Money amount) implements LabTestItem {

    public LabTest {
        Objects.requireNonNull(labId, "labId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(amount, "amount");
    }

    @Override
    public Money price() {
        return amount;
    }
}
