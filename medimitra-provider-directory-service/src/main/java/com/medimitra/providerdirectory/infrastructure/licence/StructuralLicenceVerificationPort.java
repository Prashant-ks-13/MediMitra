package com.medimitra.providerdirectory.infrastructure.licence;

import com.medimitra.common.core.Region;
import com.medimitra.providerdirectory.application.port.LicenceVerificationPort;

/**
 * Default, DEV-shaped adapter: a real registry integration (e.g. India's National Medical Register)
 * isn't documented or available yet, so this only checks the licence number is actually present —
 * fails closed on blank/missing, never a rubber stamp. {@code region} is unused today but kept on
 * the port signature since a real registry adapter would need it to pick the right registry.
 */
public class StructuralLicenceVerificationPort implements LicenceVerificationPort {

    @Override
    public boolean isValid(String licenceNumber, Region region) {
        return licenceNumber != null && !licenceNumber.isBlank();
    }
}
