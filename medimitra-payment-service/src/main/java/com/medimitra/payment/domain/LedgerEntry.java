package com.medimitra.payment.domain;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/**
 * One line of README section 10.9's append-only, hash-chained double-entry ledger — balances are
 * derived from these, never edited directly (enforced at the DB role level in production, not in
 * this code). {@code referenceId}/{@code referenceType} trace an entry back to the payment or
 * refund it recorded, beyond the minimal field list in README section 11.11's class diagram (same
 * kind of necessary addition as {@code Payment.failureReason}). Pure domain object — no Spring,
 * JPA or Kafka imports, enforced by {@code LayeredArchitectureTest}.
 */
public record LedgerEntry(
        UUID id,
        String account,
        long debitMinor,
        long creditMinor,
        String currency,
        UUID referenceId,
        String referenceType,
        String prevHash,
        String hash,
        Instant createdAt) {

    public LedgerEntry {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(account, "account");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(prevHash, "prevHash");
        Objects.requireNonNull(hash, "hash");
        Objects.requireNonNull(createdAt, "createdAt");
    }

    /** {@code prevHash} is the chain's current tip (or {@code "GENESIS"} for the very first entry) — this entry's own hash covers it, so tampering with any entry breaks every hash after it. */
    public static LedgerEntry create(
            UUID id, String account, long debitMinor, long creditMinor, String currency, UUID referenceId, String referenceType,
            String prevHash, Instant now) {
        String hash = computeHash(id, account, debitMinor, creditMinor, currency, prevHash);
        return new LedgerEntry(id, account, debitMinor, creditMinor, currency, referenceId, referenceType, prevHash, hash, now);
    }

    private static String computeHash(UUID id, String account, long debitMinor, long creditMinor, String currency, String prevHash) {
        String signingInput = id + "|" + account + "|" + debitMinor + "|" + creditMinor + "|" + currency + "|" + prevHash;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(signingInput.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
