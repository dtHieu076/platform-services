package com.workflowplatform.core.integration.domain.model;

import com.workflowplatform.core.integration.domain.valueobject.ApiKeyHash;
import com.workflowplatform.core.integration.domain.valueobject.ApiKeyPrefix;
import com.workflowplatform.core.integration.domain.valueobject.CredentialId;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ServiceCredential(
        CredentialId id,
        UUID serviceId,
        String credentialType,
        String label,
        ApiKeyPrefix apiKeyPrefix,
        ApiKeyHash apiKeyHash,
        String status,
        Instant issuedAt,
        Instant expiresAt,
        Instant revokedAt,
        UUID issuedBy,
        UUID revokedBy
) {

    public ServiceCredential {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(serviceId, "serviceId");
        Objects.requireNonNull(apiKeyPrefix, "apiKeyPrefix");
        Objects.requireNonNull(apiKeyHash, "apiKeyHash");
        Objects.requireNonNull(issuedAt, "issuedAt");

        credentialType = requireText(
                credentialType,
                "credentialType"
        );

        status = requireText(status, "status");

        label = normalizeNullableText(label);
    }

    public static ServiceCredential issue(
            UUID serviceId,
            String label,
            String prefix,
            String hash,
            Instant expiresAt,
            UUID issuedBy,
            Instant now
    ) {
        return new ServiceCredential(
                CredentialId.of(UUID.randomUUID()),
                serviceId,
                "api_key",
                label,
                ApiKeyPrefix.of(prefix),
                ApiKeyHash.of(hash),
                "active",
                now,
                expiresAt,
                null,
                issuedBy,
                null
        );
    }

    public boolean activeAt(Instant now) {
        Objects.requireNonNull(now, "now");

        return "active".equalsIgnoreCase(status)
                && revokedAt == null
                && (expiresAt == null || expiresAt.isAfter(now));
    }

    public boolean revoked() {
        return revokedAt != null
                || "revoked".equalsIgnoreCase(status);
    }

    private static String requireText(
            String value,
            String field
    ) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    field + " is required"
            );
        }

        return value.trim();
    }

    private static String normalizeNullableText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}