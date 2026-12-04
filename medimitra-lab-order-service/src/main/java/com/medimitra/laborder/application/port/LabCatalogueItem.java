package com.medimitra.laborder.application.port;

import com.medimitra.common.core.Money;

/** One priced entry from a lab's catalogue (a plain test or a panel — {@link LabCatalogueClient} doesn't distinguish, the price is already resolved either way). */
public record LabCatalogueItem(String code, String name, Money price) {
}
