package com.workflowplatform.core.integration.domain.model;

import com.workflowplatform.core.integration.domain.valueobject.ApiKeyPrefix;
import com.workflowplatform.core.integration.domain.valueobject.CredentialId;
import com.workflowplatform.core.integration.domain.valueobject.SecretReference;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ServiceCredential(
    CredentialId id,
    UUID serviceId,
    String credentialType,
    String label,
    ApiKeyPrefix apiKeyPrefix,
    SecretReference secretReference,
    String status,
    Instant issuedAt,
    Instant expiresAt,
    Instant revokedAt,
    UUID issuedBy,
    UUID revokedBy) {

  private static final String CREDENTIAL_TYPE_API_KEY = "api_key";
  private static final String STATUS_ACTIVE = "active";

  public ServiceCredential {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(apiKeyPrefix, "apiKeyPrefix");
    Objects.requireNonNull(secretReference, "secretReference");
    Objects.requireNonNull(issuedAt, "issuedAt");

    credentialType = requireText(credentialType, "credentialType");
    status = requireText(status, "status");
    label = normalizeNullableText(label);
  }

  public static ServiceCredential issueApiKey(
      UUID serviceId,
      String label,
      String prefix,
      String secretReference,
      Instant expiresAt,
      UUID issuedBy,
      Instant now) {
    return new ServiceCredential(
        CredentialId.of(UUID.randomUUID()),
        serviceId,
        CREDENTIAL_TYPE_API_KEY,
        label,
        ApiKeyPrefix.of(prefix),
        SecretReference.of(secretReference),
        STATUS_ACTIVE,
        now,
        expiresAt,
        null,
        issuedBy,
        null);
  }

  public boolean activeAt(Instant now) {
    Objects.requireNonNull(now, "now");
    return STATUS_ACTIVE.equalsIgnoreCase(status)
        && revokedAt == null
        && (expiresAt == null || expiresAt.isAfter(now));
  }

  public boolean revoked() {
    return revokedAt != null || "revoked".equalsIgnoreCase(status);
  }

  private static String requireText(String value, String field) {
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException(field + " is required");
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
