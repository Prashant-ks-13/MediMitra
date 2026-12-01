package com.medimitra.payment.application;

import java.util.Objects;
import java.util.UUID;

/** One balanced double-entry movement — {@link LedgerService#record} turns this into a debit {@link com.medimitra.payment.domain.LedgerEntry} and a matching credit one. */
public record LedgerTransaction(String debitAccount, String creditAccount, long amountMinor, String currency, UUID referenceId, String referenceType) {

    public LedgerTransaction {
        Objects.requireNonNull(debitAccount, "debitAccount");
        Objects.requireNonNull(creditAccount, "creditAccount");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(referenceId, "referenceId");
        Objects.requireNonNull(referenceType, "referenceType");
        if (amountMinor <= 0) {
            throw new IllegalArgumentException("amountMinor must be positive: " + amountMinor);
        }
    }
}
