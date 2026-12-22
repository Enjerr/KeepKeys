package com.security.keepkeys.domain.model;

import java.util.Objects;

/**
 * Immutable domain model representing a stored credential entry in KeepKeys.
 * Pure Java (no Android framework dependencies).
 */
public final class CredentialEntry {

    private final String id;
    private final String label;
    private final String username;
    private final String secret;
    private final long updatedAtEpochMillis;

    public CredentialEntry(
            String id,
            String label,
            String username,
            String secret,
            long updatedAtEpochMillis
    ) {
        this.id = requireNonBlank(id, "id");
        this.label = requireNonBlank(label, "label");
        this.username = requireNonBlank(username, "username");
        this.secret = Objects.requireNonNull(secret, "secret must not be null");
        this.updatedAtEpochMillis = updatedAtEpochMillis;
    }

    public static CredentialEntry of(String id, String label, String username, String secret) {
        return new CredentialEntry(id, label, username, secret, System.currentTimeMillis());
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " must not be null or blank");
        }
        return value.trim();
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public String getUsername() {
        return username;
    }

    public String getSecret() {
        return secret;
    }

    public long getUpdatedAtEpochMillis() {
        return updatedAtEpochMillis;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CredentialEntry)) {
            return false;
        }
        CredentialEntry that = (CredentialEntry) o;
        return updatedAtEpochMillis == that.updatedAtEpochMillis
                && id.equals(that.id)
                && label.equals(that.label)
                && username.equals(that.username)
                && secret.equals(that.secret);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, label, username, secret, updatedAtEpochMillis);
    }

    @Override
    public String toString() {
        return "CredentialEntry{"
                + "id='" + id + '\''
                + ", label='" + label + '\''
                + ", username='" + username + '\''
                + ", secret='***'"
                + ", updatedAtEpochMillis=" + updatedAtEpochMillis
                + '}';
    }
}
