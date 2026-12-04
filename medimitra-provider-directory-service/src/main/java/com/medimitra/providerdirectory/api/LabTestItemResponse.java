package com.medimitra.providerdirectory.api;

import com.medimitra.common.core.Money;
import com.medimitra.providerdirectory.domain.LabPanel;
import com.medimitra.providerdirectory.domain.LabTest;
import com.medimitra.providerdirectory.domain.LabTestItem;
import java.util.List;
import java.util.UUID;

/** {@code testCodes}/{@code discountMinor} are only ever non-null for a {@code PANEL}; {@code priceAmountMinor} is always {@link LabTestItem#price()}'s already-computed result. */
public record LabTestItemResponse(
        UUID labId, String code, String name, String type, long priceAmountMinor, String priceCurrency, List<String> testCodes,
        Long discountMinor) {

    public static LabTestItemResponse from(LabTestItem item) {
        Money price = item.price();
        return switch (item) {
            case LabTest test -> new LabTestItemResponse(test.labId(), test.code(), test.name(), "TEST", price.amountMinor(), price.currency(), null, null);
            case LabPanel panel -> new LabTestItemResponse(
                    panel.labId(), panel.code(), panel.name(), "PANEL", price.amountMinor(), price.currency(),
                    panel.tests().stream().map(LabTest::code).toList(), panel.discount().amountMinor());
        };
    }
}
