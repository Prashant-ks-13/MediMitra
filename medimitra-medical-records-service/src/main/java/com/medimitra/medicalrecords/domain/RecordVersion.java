package com.medimitra.medicalrecords.domain;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;

/**
 * A memento: the pre-correction snapshot of some other entity, kept for audit (README section
 * 11.6). {@code entityType}/{@code entityId} are generic by design — correction audit trails for
 * other record types can reuse this same table later; only {@code Observation} corrections create
 * one today. {@code contentHash} lets a later integrity check detect tampering with the stored
 * snapshot without needing to compare the full JSON. Pure domain object — no Spring, JPA or Kafka
 * imports, enforced by {@code LayeredArchitectureTest}.
 */
public record RecordVersion(
        UUID id, String entityType, UUID entityId, String snapshotJson, String contentHash, UUID changedBy, String reason, Instant changedAt) {

    public RecordVersion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(entityId, "entityId");
        Objects.requireNonNull(snapshotJson, "snapshotJson");
        Objects.requireNonNull(contentHash, "contentHash");
        Objects.requireNonNull(changedBy, "changedBy");
        Objects.requireNonNull(changedAt, "changedAt");
    }

    public static RecordVersion snapshot(UUID id, String entityType, UUID entityId, String snapshotJson, UUID changedBy, String reason, Instant now) {
        return new RecordVersion(id, entityType, entityId, snapshotJson, sha256(snapshotJson), changedBy, reason, now);
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
