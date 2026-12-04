package com.medimitra.providerdirectory.domain;

import com.medimitra.common.core.Money;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * The Composite's composite: a bundle of {@link LabTest}s sold together at a discount. Children
 * are restricted to {@code LabTest} leaves rather than {@code LabTestItem} generally — real lab
 * panels are a flat bundle of individual tests, never a panel of panels, so this deliberately
 * doesn't support that recursion the LLD's class diagram would otherwise allow.
 */
public record LabPanel(UUID labId, String code, String name, List<LabTest> tests, Money discount) implements LabTestItem {

    public LabPanel {
        Objects.requireNonNull(labId, "labId");
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(discount, "discount");
        if (tests == null || tests.isEmpty()) {
            throw new IllegalArgumentException("a panel must contain at least one test");
        }
        tests = List.copyOf(tests);
    }

    @Override
    public Money price() {
        Money sum = tests.stream().map(LabTest::amount).reduce(Money.zero(discount.currency()), Money::add);
        return sum.subtract(discount);
    }
}
