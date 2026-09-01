package com.workflowplatform.core.integration.interfaces.rest.response;

import java.time.Instant;
import java.util.UUID;

public record CredentialCreatedResponse(UUID credentialId, UUID serviceId, String apiKey, String apiKeyPrefix, Instant expiresAt) {}
