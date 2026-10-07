package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record CredentialCreatedView(
    UUID credentialId,
    UUID serviceId,
    String credentialType,
    String secret,
    String apiKeyPrefix,
    Instant issuedAt,
    Instant expiresAt,
    String credentialStatus,
    String serviceLifecycleStatus,
    String warning) {
  public CredentialCreatedView {
    Objects.requireNonNull(credentialId, "credentialId");
    Objects.requireNonNull(serviceId, "serviceId");
    Objects.requireNonNull(credentialType, "credentialType");
    Objects.requireNonNull(secret, "secret");
    Objects.requireNonNull(apiKeyPrefix, "apiKeyPrefix");
    Objects.requireNonNull(issuedAt, "issuedAt");
    Objects.requireNonNull(credentialStatus, "credentialStatus");
    Objects.requireNonNull(serviceLifecycleStatus, "serviceLifecycleStatus");
    Objects.requireNonNull(warning, "warning");
  }
}
