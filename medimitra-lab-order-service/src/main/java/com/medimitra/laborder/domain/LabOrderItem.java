package com.medimitra.laborder.domain;

import com.medimitra.common.core.Money;
import java.util.Objects;

/** README section 11.10's {@code LabOrderItem} — a snapshot of one test's price at booking time, resolved from Provider Directory's catalogue and never re-priced afterward. */
public record LabOrderItem(String testCode, String name, Money amount) {

    public LabOrderItem {
        Objects.requireNonNull(testCode, "testCode");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(amount, "amount");
    }
}
