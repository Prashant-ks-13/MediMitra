package com.medimitra.payment.domain;

/** Account naming convention shared by every {@code LedgerTransaction} this service records. */
public final class LedgerAccounts {

    /** Where captured funds sit until settled — one per provider, since each settles independently. */
    public static final String PROVIDER_CLEARING_PREFIX = "PROVIDER_CLEARING:";

    /** What the platform owes patients for captured-but-not-yet-refunded money. */
    public static final String PATIENT_RECEIVABLES = "PATIENT_RECEIVABLES";

    private LedgerAccounts() {
    }

    public static String providerClearing(ProviderType provider) {
        return PROVIDER_CLEARING_PREFIX + provider.name();
    }
}
