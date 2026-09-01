package com.workflowplatform.core.integration.application.view;

import java.time.Instant;
import java.util.UUID;

public record CredentialCreatedView(UUID credentialId, UUID serviceId, String apiKey, String apiKeyPrefix, Instant expiresAt) {
}
