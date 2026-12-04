package com.medimitra.providerdirectory.domain;

import com.medimitra.common.core.Money;
import java.util.UUID;

/**
 * README section 11.8's Composite: a {@link LabPanel}'s price is the sum of its children minus
 * its discount. {@code code} is unique within one {@link Lab}'s catalogue (not globally). Pure
 * domain type — no Spring, JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public sealed interface LabTestItem permits LabTest, LabPanel {

    UUID labId();

    String code();

    String name();

    Money price();
}
