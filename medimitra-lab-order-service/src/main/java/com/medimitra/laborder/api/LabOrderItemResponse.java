package com.medimitra.laborder.api;

import com.medimitra.laborder.domain.LabOrderItem;

public record LabOrderItemResponse(String testCode, String name, long amountMinor, String currency) {

    public static LabOrderItemResponse from(LabOrderItem item) {
        return new LabOrderItemResponse(item.testCode(), item.name(), item.amount().amountMinor(), item.amount().currency());
    }
}
