package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record CredentialCreatedResponse(
    UUID credentialId,
    UUID serviceId,
    String credentialType,
    String secret,
    String apiKeyPrefix,
    Instant issuedAt,
    Instant expiresAt,
    String credentialStatus,
    String serviceLifecycleStatus,
    String warning) {}
