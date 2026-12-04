package com.medimitra.providerdirectory.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.medimitra.common.core.Money;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LabPanelTest {

    private static final UUID LAB_ID = UUID.randomUUID();

    @Test
    void priceIsTheSumOfItsTestsMinusTheDiscount() {
        LabTest cbc = new LabTest(LAB_ID, "CBC", "Complete Blood Count", new Money(50_00, "INR"));
        LabTest lipid = new LabTest(LAB_ID, "LIPID", "Lipid Profile", new Money(80_00, "INR"));
        LabPanel panel = new LabPanel(LAB_ID, "HEALTH-BASIC", "Basic Health Panel", List.of(cbc, lipid), new Money(10_00, "INR"));

        assertEquals(new Money(120_00, "INR"), panel.price());
    }

    @Test
    void rejectsAnEmptyPanel() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new LabPanel(LAB_ID, "EMPTY", "Empty", List.of(), new Money(0, "INR")));
    }
}
